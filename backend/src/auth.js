const jwt = require('jsonwebtoken');

function getJwtSecret() {
  return process.env.JWT_SECRET || 'dev-insecure-secret-change-me';
}

function signParentToken(parentId) {
  return jwt.sign({ sub: parentId, parentId }, getJwtSecret(), { expiresIn: '30d' });
}

function extractBearerToken(req) {
  const header = req.headers.authorization || '';
  if (header.startsWith('Bearer ')) {
    return header.slice(7).trim();
  }
  return '';
}

function requireParentAuth(req, res, next) {
  const token = extractBearerToken(req);
  if (!token) {
    return res.status(401).json({ error: 'missing_token' });
  }
  try {
    const payload = jwt.verify(token, getJwtSecret());
    const parentId = payload.parentId || payload.sub;
    if (!parentId) {
      return res.status(401).json({ error: 'invalid_token' });
    }
    req.parentId = parentId;
    return next();
  } catch (err) {
    return res.status(401).json({ error: 'invalid_token' });
  }
}

function requireDeviceAuth(db) {
  return (req, res, next) => {
    const token = extractBearerToken(req) || req.headers['x-device-token'] || '';
    if (!token) {
      return res.status(401).json({ error: 'missing_device_token' });
    }
    const child = db
      .prepare('SELECT id, parent_id, name FROM children WHERE device_token = ?')
      .get(token);
    if (!child) {
      return res.status(401).json({ error: 'invalid_device_token' });
    }
    req.child = child;
    req.childId = child.id;
    return next();
  };
}

module.exports = {
  signParentToken,
  requireParentAuth,
  requireDeviceAuth,
};
