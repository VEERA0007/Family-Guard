#!/usr/bin/env node
/**
 * Runs every time the server is started from start-server.bat / start-server.sh:
 *  1. Copies the current database into backend/backups/ with a timestamp,
 *     so a backup always exists before the server touches the file again.
 *  2. Keeps only the most recent 10 backups (prunes older ones).
 *  3. Prints this computer's LAN IP address(es), since that's what you type
 *     into the phone apps' "Server address" field.
 *  4. Starts the actual server (src/server.js) in this same process/window.
 */
require('dotenv').config();
const fs = require('fs');
const os = require('os');
const path = require('path');

const BACKEND_ROOT = path.join(__dirname, '..');
const DB_PATH = process.env.DB_PATH || path.join(BACKEND_ROOT, 'data', 'familyguard.db');
const BACKUPS_DIR = path.join(BACKEND_ROOT, 'backups');
const MAX_BACKUPS = 10;

function backupDatabase() {
  if (!fs.existsSync(DB_PATH)) {
    console.log('No existing database yet -- nothing to back up (this is normal on first run).');
    return;
  }
  fs.mkdirSync(BACKUPS_DIR, { recursive: true });

  const stamp = new Date().toISOString().replace(/[:.]/g, '-');
  const backupPath = path.join(BACKUPS_DIR, `familyguard-${stamp}.db`);
  fs.copyFileSync(DB_PATH, backupPath);
  console.log(`Backed up database -> ${path.relative(BACKEND_ROOT, backupPath)}`);

  const backups = fs.readdirSync(BACKUPS_DIR)
    .filter((f) => f.endsWith('.db'))
    .sort(); // ISO timestamps in the filename sort chronologically
  const toDelete = backups.slice(0, Math.max(0, backups.length - MAX_BACKUPS));
  for (const file of toDelete) {
    fs.unlinkSync(path.join(BACKUPS_DIR, file));
    console.log(`Removed old backup: ${file}`);
  }
}

function printLanAddresses() {
  const port = process.env.PORT || 4000;
  const interfaces = os.networkInterfaces();
  const addresses = [];
  for (const name of Object.keys(interfaces)) {
    for (const iface of interfaces[name] ?? []) {
      if (iface.family === 'IPv4' && !iface.internal) addresses.push(iface.address);
    }
  }
  console.log('');
  console.log('========================================================');
  if (addresses.length === 0) {
    console.log('Could not detect a LAN IP address -- check your Wi-Fi/network connection.');
  } else {
    console.log('In each Family Guard app, set "Server address" to one of:');
    addresses.forEach((addr) => console.log(`  http://${addr}:${port}/`));
    console.log('(use whichever one matches the Wi-Fi network your phone is also on)');
  }
  console.log('========================================================');
  console.log('');
}

backupDatabase();
printLanAddresses();
require(path.join(BACKEND_ROOT, 'src', 'server.js'));
