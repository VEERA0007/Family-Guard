const express = require('express');
const { nanoid } = require('nanoid');
const db = require('../db');
const { requireParentAuth } = require('../auth');

const router = express.Router();
router.use(requireParentAuth);

function assertOwnsChild(req, res, childId) {
  const child = db.prepare('SELECT * FROM children WHERE id = ? AND parent_id = ?')
    .get(childId, req.parentId);
  if (!child) {
    res.status(404).json({ error: 'child_not_found' });
    return null;
  }
  return child;
}

// ---- Children & pairing ----

router.post('/children', (req, res) => {
  const { name } = req.body;
  if (!name) return res.status(400).json({ error: 'name_required' });
  const id = nanoid();
  db.prepare('INSERT INTO children (id, parent_id, name, created_at) VALUES (?, ?, ?, ?)')
    .run(id, req.parentId, name, Date.now());
  db.prepare('INSERT INTO screen_time_limits (child_id) VALUES (?)').run(id);
  res.json({ id, name });
});

router.get('/children', (req, res) => {
  const children = db.prepare('SELECT id, name, device_token IS NOT NULL AS paired, created_at FROM children WHERE parent_id = ?')
    .all(req.parentId);
  res.json(children);
});

// Generate a short-lived pairing code the child app will exchange for a device_token.
router.post('/children/:childId/pairing-code', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  const code = String(Math.floor(100000 + Math.random() * 900000)); // 6 digits
  const expires = Date.now() + 10 * 60 * 1000; // 10 minutes
  db.prepare('UPDATE children SET pairing_code = ?, pairing_code_expires = ? WHERE id = ?')
    .run(code, expires, child.id);
  res.json({ code, expiresAt: expires });
});

// ---- Screen time ----

router.get('/children/:childId/limits', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  const limits = db.prepare('SELECT * FROM screen_time_limits WHERE child_id = ?').get(child.id);
  res.json(limits);
});

router.put('/children/:childId/limits', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  const { dailyLimitMinutes, bedtimeStart, bedtimeEnd, instantBlock } = req.body;
  db.prepare(`UPDATE screen_time_limits SET
      daily_limit_minutes = COALESCE(?, daily_limit_minutes),
      bedtime_start = COALESCE(?, bedtime_start),
      bedtime_end = COALESCE(?, bedtime_end),
      instant_block = COALESCE(?, instant_block)
    WHERE child_id = ?`)
    .run(dailyLimitMinutes, bedtimeStart, bedtimeEnd, instantBlock === undefined ? undefined : (instantBlock ? 1 : 0), child.id);
  res.json({ ok: true });
});

router.get('/children/:childId/usage', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  const date = req.query.date || new Date().toISOString().slice(0, 10);
  const rows = db.prepare('SELECT package_name, minutes FROM usage_events WHERE child_id = ? AND date = ? ORDER BY minutes DESC')
    .all(child.id, date);
  const totalMinutes = rows.reduce((sum, r) => sum + r.minutes, 0);
  res.json({ date, totalMinutes, apps: rows });
});

// ---- Apps ----

router.get('/children/:childId/apps', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  const apps = db.prepare(`
    SELECT ia.package_name, ia.app_label, ia.first_seen, ia.last_seen,
           COALESCE(ar.blocked, 0) AS blocked, ar.daily_limit_minutes
    FROM installed_apps ia
    LEFT JOIN app_rules ar ON ar.child_id = ia.child_id AND ar.package_name = ia.package_name
    WHERE ia.child_id = ?
    ORDER BY ia.app_label
  `).all(child.id);
  res.json(apps);
});

router.put('/children/:childId/apps/:packageName/rule', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  const { blocked, dailyLimitMinutes } = req.body;
  const existing = db.prepare('SELECT id FROM app_rules WHERE child_id = ? AND package_name = ?')
    .get(child.id, req.params.packageName);
  if (existing) {
    db.prepare('UPDATE app_rules SET blocked = ?, daily_limit_minutes = ? WHERE id = ?')
      .run(blocked ? 1 : 0, dailyLimitMinutes ?? null, existing.id);
  } else {
    db.prepare('INSERT INTO app_rules (id, child_id, package_name, blocked, daily_limit_minutes) VALUES (?, ?, ?, ?, ?)')
      .run(nanoid(), child.id, req.params.packageName, blocked ? 1 : 0, dailyLimitMinutes ?? null);
  }
  res.json({ ok: true });
});

// ---- Location & geofences ----

router.get('/children/:childId/location/latest', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  const loc = db.prepare('SELECT * FROM locations WHERE child_id = ? ORDER BY recorded_at DESC LIMIT 1')
    .get(child.id);
  res.json(loc || null);
});

router.get('/children/:childId/location/history', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  const since = Number(req.query.since) || Date.now() - 24 * 3600 * 1000;
  const rows = db.prepare('SELECT * FROM locations WHERE child_id = ? AND recorded_at >= ? ORDER BY recorded_at ASC')
    .all(child.id, since);
  res.json(rows);
});

router.post('/children/:childId/geofences', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  const { name, latitude, longitude, radiusMeters, alertOnArrive, alertOnLeave } = req.body;
  const id = nanoid();
  db.prepare(`INSERT INTO geofences (id, child_id, name, latitude, longitude, radius_meters, alert_on_arrive, alert_on_leave)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?)`)
    .run(id, child.id, name, latitude, longitude, radiusMeters || 150, alertOnArrive ? 1 : 0, alertOnLeave ? 1 : 0);
  res.json({ id });
});

router.get('/children/:childId/geofences', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  res.json(db.prepare('SELECT * FROM geofences WHERE child_id = ?').all(child.id));
});

router.delete('/children/:childId/geofences/:geofenceId', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  db.prepare('DELETE FROM geofences WHERE id = ? AND child_id = ?').run(req.params.geofenceId, child.id);
  res.json({ ok: true });
});

// ---- Website rules & history ----

router.get('/children/:childId/browsing-history', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  const rows = db.prepare('SELECT * FROM browsing_history WHERE child_id = ? ORDER BY visited_at DESC LIMIT 500')
    .all(child.id);
  res.json(rows);
});

router.post('/children/:childId/website-rules', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  const { domain, blocked } = req.body;
  db.prepare(`INSERT INTO website_rules (id, child_id, domain, blocked) VALUES (?, ?, ?, ?)
    ON CONFLICT(child_id, domain) DO UPDATE SET blocked = excluded.blocked`)
    .run(nanoid(), child.id, domain, blocked ? 1 : 0);
  res.json({ ok: true });
});

router.get('/children/:childId/website-rules', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  res.json(db.prepare('SELECT * FROM website_rules WHERE child_id = ?').all(child.id));
});

// ---- Alerts ----

router.get('/children/:childId/alerts', (req, res) => {
  const child = assertOwnsChild(req, res, req.params.childId);
  if (!child) return;
  res.json(db.prepare('SELECT * FROM alerts WHERE child_id = ? ORDER BY created_at DESC LIMIT 100').all(child.id));
});

module.exports = router;
