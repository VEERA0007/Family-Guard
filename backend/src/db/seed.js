const bcrypt = require('bcryptjs');
const { nanoid } = require('nanoid');
const db = require('./index');

/**
 * Ensures a default parent account exists so the parent app can log in
 * immediately after a fresh deploy, without going through registration
 * first. Controlled by SEED_PARENT_EMAIL / SEED_PARENT_PASSWORD env vars
 * (defaults below are for this user's own personal deployment). Set
 * SEED_PARENT_EMAIL="" to disable seeding entirely.
 */
function seedDefaultParent() {
  const email = process.env.SEED_PARENT_EMAIL ?? 'Veere.official199@gmail.com';
  const password = process.env.SEED_PARENT_PASSWORD ?? '202701';
  if (!email || !password) return;

  const existing = db.prepare('SELECT id FROM parents WHERE email = ?').get(email);
  if (existing) return;

  const id = nanoid();
  const hash = bcrypt.hashSync(password, 10);
  db.prepare('INSERT INTO parents (id, email, password_hash, created_at) VALUES (?, ?, ?, ?)')
    .run(id, email, hash, Date.now());
  console.log(`Seeded default parent account: ${email}`);
}

module.exports = { seedDefaultParent };
