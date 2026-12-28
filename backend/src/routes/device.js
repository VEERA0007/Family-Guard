const express = require('express');
const { nanoid } = require('nanoid');
const db = require('../db');
const { requireDeviceAuth } = require('../auth');

const router = express.Router();

// Pairing: child app submits the 6-digit code shown/entered during setup and
// gets back a long-lived device_token to use for every future request.
router.post('/pair', (req, res) => {
  const { code } = req.body;
  if (!code) return res.status(400).json({ error: 'code_required' });
  const child = db.prepare('SELECT * FROM children WHERE pairing_code = ? AND pairing_code_expires > ?')
    .get(code, Date.now());
  if (!child) return res.status(400).json({ error: 'invalid_or_expired_code' });

  const deviceToken = nanoid(40);
  db.prepare('UPDATE children SET device_token = ?, pairing_code = NULL, pairing_code_expires = NULL WHERE id = ?')
    .run(deviceToken, child.id);
  res.json({ deviceToken, childId: child.id, childName: child.name });
});

router.use(requireDeviceAuth(db));

// Pull current config (limits, app rules, website rules, geofences) in one call
// so the child app can sync on a schedule without many round trips.
router.get('/config', (req, res) => {
  const childId = req.child.id;
  const limits = db.prepare('SELECT * FROM screen_time_limits WHERE child_id = ?').get(childId);
  const appRules = db.prepare('SELECT * FROM app_rules WHERE child_id = ?').all(childId);
  const websiteRules = db.prepare('SELECT * FROM website_rules WHERE child_id = ?').all(childId);
  const geofences = db.prepare('SELECT * FROM geofences WHERE child_id = ?').all(childId);
  res.json({ limits, appRules, websiteRules, geofences });
});

// ---- Reporting endpoints (child -> server) ----

router.post('/report/installed-apps', (req, res) => {
  const childId = req.child.id;
  const { apps } = req.body; // [{ packageName, appLabel }]
  const now = Date.now();
  const insert = db.prepare(`INSERT INTO installed_apps (id, child_id, package_name, app_label, first_seen, last_seen)
    VALUES (?, ?, ?, ?, ?, ?)
    ON CONFLICT(child_id, package_name) DO UPDATE SET last_seen = excluded.last_seen, app_label = excluded.app_label`);
  const existingPackages = new Set(
    db.prepare('SELECT package_name FROM installed_apps WHERE child_id = ?').all(childId).map(r => r.package_name)
  );
  const insertAlert = db.prepare('INSERT INTO alerts (id, child_id, type, message, created_at) VALUES (?, ?, ?, ?, ?)');

  const tx = db.transaction((apps) => {
    for (const app of apps) {
      insert.run(nanoid(), childId, app.packageName, app.appLabel || app.packageName, now, now);
      if (!existingPackages.has(app.packageName)) {
        insertAlert.run(nanoid(), childId, 'new_app_installed', `New app installed: ${app.appLabel || app.packageName}`, now);
      }
    }
  });
  tx(apps || []);
  res.json({ ok: true });
});

router.post('/report/usage', (req, res) => {
  const childId = req.child.id;
  const { date, usage } = req.body; // usage: [{ packageName, minutes }]
  const now = Date.now();
  const upsert = db.prepare(`INSERT INTO usage_events (id, child_id, package_name, date, minutes, updated_at)
    VALUES (?, ?, ?, ?, ?, ?)
    ON CONFLICT(child_id, package_name, date) DO UPDATE SET minutes = excluded.minutes, updated_at = excluded.updated_at`);
  const tx = db.transaction((usage) => {
    for (const u of usage) {
      upsert.run(nanoid(), childId, u.packageName, date, u.minutes, now);
    }
  });
  tx(usage || []);
  res.json({ ok: true });
});

router.post('/report/location', (req, res) => {
  const childId = req.child.id;
  const { latitude, longitude, accuracy } = req.body;
  const now = Date.now();
  db.prepare('INSERT INTO locations (id, child_id, latitude, longitude, accuracy, recorded_at) VALUES (?, ?, ?, ?, ?, ?)')
    .run(nanoid(), childId, latitude, longitude, accuracy || null, now);

  // Simple geofence check (haversine distance)
  const geofences = db.prepare('SELECT * FROM geofences WHERE child_id = ?').all(childId);
  for (const gf of geofences) {
    const distance = haversineMeters(latitude, longitude, gf.latitude, gf.longitude);
    const inside = distance <= gf.radius_meters;
    const lastEvent = db.prepare(`SELECT * FROM geofence_events WHERE child_id = ? AND geofence_id = ?
      ORDER BY occurred_at DESC LIMIT 1`).get(childId, gf.id);
    const wasInside = lastEvent && lastEvent.event_type === 'arrive';

    if (inside && !wasInside && gf.alert_on_arrive) {
      db.prepare('INSERT INTO geofence_events (id, child_id, geofence_id, event_type, occurred_at) VALUES (?, ?, ?, ?, ?)')
        .run(nanoid(), childId, gf.id, 'arrive', now);
      db.prepare('INSERT INTO alerts (id, child_id, type, message, created_at) VALUES (?, ?, ?, ?, ?)')
        .run(nanoid(), childId, 'geofence', `Arrived at ${gf.name}`, now);
    } else if (!inside && wasInside && gf.alert_on_leave) {
      db.prepare('INSERT INTO geofence_events (id, child_id, geofence_id, event_type, occurred_at) VALUES (?, ?, ?, ?, ?)')
        .run(nanoid(), childId, gf.id, 'leave', now);
      db.prepare('INSERT INTO alerts (id, child_id, type, message, created_at) VALUES (?, ?, ?, ?, ?)')
        .run(nanoid(), childId, 'geofence', `Left ${gf.name}`, now);
    }
  }

  res.json({ ok: true });
});

router.post('/report/browsing', (req, res) => {
  const childId = req.child.id;
  const { visits } = req.body; // [{ url, title, visitedAt }]
  const insert = db.prepare('INSERT INTO browsing_history (id, child_id, url, domain, title, visited_at) VALUES (?, ?, ?, ?, ?, ?)');
  const tx = db.transaction((visits) => {
    for (const v of visits) {
      let domain = v.url;
      try { domain = new URL(v.url).hostname; } catch (_) { /* keep raw url if unparsable */ }
      insert.run(nanoid(), childId, v.url, domain, v.title || null, v.visitedAt || Date.now());
    }
  });
  tx(visits || []);
  res.json({ ok: true });
});

function haversineMeters(lat1, lon1, lat2, lon2) {
  const R = 6371000;
  const toRad = (d) => (d * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLon = toRad(lon2 - lon1);
  const a = Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLon / 2) ** 2;
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

module.exports = router;
