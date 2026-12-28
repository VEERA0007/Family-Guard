const jwt = require('jsonwebtoken');

const JWT_SECRET = process.env.JWT_SECRET || 'dev-secret-change-me';

function signParentToken(parentId) {
  return jwt.sign({ sub: parentId, role: 'parent' }, JWT_SECRET, { expiresIn: '30d' });
}

function requireParentAuth(req, res, next) {
  const header = req.headers.authorization || '';
  const token = header.startsWith('Bearer ') ? header.slice(7) : null;
  if (!token) return res.status(401).json({ error: 'missing_token' });
  try {
    const payload = jwt.verify(token, JWT_SECRET);
    if (payload.role !== 'parent') throw new Error('wrong_role');
    req.parentId = payload.sub;
    next();
  } catch (e) {
    return res.status(401).json({ error: 'invalid_token' });
  }
}

// Child devices authenticate with a long-lived device_token (set at pairing time),
// sent as "Authorization: Device <token>". This is simpler than JWT refresh for
// a device that may be offline for long periods.
function requireDeviceAuth(db) {
  return (req, res, next) => {
    const header = req.headers.authorization || '';
    const token = header.startsWith('Device ') ? header.slice(7) : null;
    if (!token) return res.status(401).json({ error: 'missing_device_token' });
    const child = db.prepare('SELECT * FROM children WHERE device_token = ?').get(token);
    if (!child) return res.status(401).json({ error: 'invalid_device_token' });
    req.child = child;
    next();
  };
}

module.exports = { signParentToken, requireParentAuth, requireDeviceAuth, JWT_SECRET };
