-- Family Guard database schema

CREATE TABLE IF NOT EXISTS parents (
  id TEXT PRIMARY KEY,
  email TEXT UNIQUE NOT NULL,
  password_hash TEXT NOT NULL,
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS children (
  id TEXT PRIMARY KEY,
  parent_id TEXT NOT NULL REFERENCES parents(id),
  name TEXT NOT NULL,
  pairing_code TEXT,
  pairing_code_expires INTEGER,
  device_token TEXT UNIQUE, -- set once the child device binds
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS screen_time_limits (
  child_id TEXT PRIMARY KEY REFERENCES children(id),
  daily_limit_minutes INTEGER NOT NULL DEFAULT 180,
  bedtime_start TEXT NOT NULL DEFAULT '21:00',
  bedtime_end TEXT NOT NULL DEFAULT '07:00',
  instant_block INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS app_rules (
  id TEXT PRIMARY KEY,
  child_id TEXT NOT NULL REFERENCES children(id),
  package_name TEXT NOT NULL,
  app_label TEXT,
  blocked INTEGER NOT NULL DEFAULT 0,
  daily_limit_minutes INTEGER,
  UNIQUE(child_id, package_name)
);

CREATE TABLE IF NOT EXISTS installed_apps (
  id TEXT PRIMARY KEY,
  child_id TEXT NOT NULL REFERENCES children(id),
  package_name TEXT NOT NULL,
  app_label TEXT,
  first_seen INTEGER NOT NULL,
  last_seen INTEGER NOT NULL,
  UNIQUE(child_id, package_name)
);

CREATE TABLE IF NOT EXISTS usage_events (
  id TEXT PRIMARY KEY,
  child_id TEXT NOT NULL REFERENCES children(id),
  package_name TEXT NOT NULL,
  date TEXT NOT NULL,          -- YYYY-MM-DD local date on device
  minutes INTEGER NOT NULL DEFAULT 0,
  updated_at INTEGER NOT NULL,
  UNIQUE(child_id, package_name, date)
);

CREATE TABLE IF NOT EXISTS locations (
  id TEXT PRIMARY KEY,
  child_id TEXT NOT NULL REFERENCES children(id),
  latitude REAL NOT NULL,
  longitude REAL NOT NULL,
  accuracy REAL,
  recorded_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS geofences (
  id TEXT PRIMARY KEY,
  child_id TEXT NOT NULL REFERENCES children(id),
  name TEXT NOT NULL,
  latitude REAL NOT NULL,
  longitude REAL NOT NULL,
  radius_meters INTEGER NOT NULL DEFAULT 150,
  alert_on_arrive INTEGER NOT NULL DEFAULT 1,
  alert_on_leave INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS geofence_events (
  id TEXT PRIMARY KEY,
  child_id TEXT NOT NULL REFERENCES children(id),
  geofence_id TEXT NOT NULL REFERENCES geofences(id),
  event_type TEXT NOT NULL, -- 'arrive' | 'leave'
  occurred_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS browsing_history (
  id TEXT PRIMARY KEY,
  child_id TEXT NOT NULL REFERENCES children(id),
  url TEXT NOT NULL,
  domain TEXT NOT NULL,
  title TEXT,
  visited_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS website_rules (
  id TEXT PRIMARY KEY,
  child_id TEXT NOT NULL REFERENCES children(id),
  domain TEXT NOT NULL,
  blocked INTEGER NOT NULL DEFAULT 1,
  UNIQUE(child_id, domain)
);

CREATE TABLE IF NOT EXISTS alerts (
  id TEXT PRIMARY KEY,
  child_id TEXT NOT NULL REFERENCES children(id),
  type TEXT NOT NULL,      -- 'new_app_installed' | 'geofence' | 'limit_reached' | ...
  message TEXT NOT NULL,
  read INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL
);
