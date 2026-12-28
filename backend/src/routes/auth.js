const express = require('express');
const bcrypt = require('bcryptjs');
const { nanoid } = require('nanoid');
const db = require('../db');
const { signParentToken } = require('../auth');

const router = express.Router();

router.post('/register', (req, res) => {
  const { email, password } = req.body;
  if (!email || !password || password.length < 8) {
    return res.status(400).json({ error: 'email_and_password_min_8_required' });
  }
  const existing = db.prepare('SELECT id FROM parents WHERE email = ?').get(email);
  if (existing) return res.status(409).json({ error: 'email_already_registered' });

  const id = nanoid();
  const hash = bcrypt.hashSync(password, 10);
  db.prepare('INSERT INTO parents (id, email, password_hash, created_at) VALUES (?, ?, ?, ?)')
    .run(id, email, hash, Date.now());

  const token = signParentToken(id);
  res.json({ token, parentId: id });
});

router.post('/login', (req, res) => {
  const { email, password } = req.body;
  const parent = db.prepare('SELECT * FROM parents WHERE email = ?').get(email);
  if (!parent || !bcrypt.compareSync(password || '', parent.password_hash)) {
    return res.status(401).json({ error: 'invalid_credentials' });
  }
  const token = signParentToken(parent.id);
  res.json({ token, parentId: parent.id });
});

module.exports = router;
