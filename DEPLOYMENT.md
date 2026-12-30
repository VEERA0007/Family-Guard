# Deploying the Family Guard backend

The backend is a single Node/Express process backed by a local SQLite file.
It has no external dependencies (no managed database, no message queue), so
it can run anywhere that can run a container or a Node process: a small VPS,
a home server, or your own machine on the same network as the phones.

The two Android apps only need one thing from you after deployment: the
server's base URL, entered once in each app (`DevicePrefs` / `ParentPrefs`,
currently defaulted to the Android emulator's `10.0.2.2` loopback alias for
local development).

## Option A — Docker (recommended)

Requires Docker and the Compose plugin (`docker compose version` to check).

```bash
cd family-guard

# 1. Set a real JWT secret (anyone with this value can mint parent tokens)
cp backend/.env.example .env
# edit .env and set JWT_SECRET to a long random string, e.g.:
#   openssl rand -hex 32

# 2. Build and start
docker compose up -d --build

# 3. Confirm it's healthy
curl http://localhost:4000/health
# -> {"ok":true,"service":"family-guard-backend"}
```

What this gives you:
- The API on port `4000` (change the left-hand side of the `ports:` mapping
  in `docker-compose.yml` to expose a different host port).
- The SQLite database persisted in the named Docker volume
  `family-guard-data`, so `docker compose down` / `up` again does not lose
  data. `docker compose down -v` *does* delete it — only do that on purpose.
- Automatic restart on reboot or crash (`restart: unless-stopped`).
- A container healthcheck (`docker ps` shows `healthy`/`unhealthy`) that
  CI also runs against every image it builds.

Common follow-ups:

```bash
docker compose logs -f backend   # tail logs
docker compose restart backend   # restart after an .env change
docker compose pull && docker compose up -d --build   # redeploy after a git pull
```

### Exposing it to the internet

The phones just need to reach the server's URL, so you have a few options
depending on where you run it:
- **Same Wi-Fi / local network only**: point the apps at
  `http://<server-lan-ip>:4000/`. Nothing further to do, but it only works
  while both phones are on that network.
- **A VPS or home server with a public IP**: put a reverse proxy (e.g.
  Caddy or nginx) in front of port 4000 to get HTTPS with a real certificate
  — plain HTTP should not be used for pairing codes and location data over
  the open internet. A minimal Caddy config is a `Caddyfile` with:
  ```
  your-domain.example.com {
      reverse_proxy localhost:4000
  }
  ```
  Caddy handles the TLS certificate automatically. Point the apps at
  `https://your-domain.example.com/`.
- **A platform like Fly.io / Railway / Render**: these build directly from
  the `backend/Dockerfile` in this repo; set `JWT_SECRET` as a secret in
  their dashboard and attach a persistent volume mounted at `/app/data` (all
  three platforms support this). No code changes needed.

## Option B — Plain Node (no Docker)

Useful for a quick local test or a server where you'd rather not run Docker.

```bash
cd family-guard/backend
npm ci
cp .env.example .env   # or export the three variables yourself
# edit .env: set JWT_SECRET, and change DB_PATH to a relative path like
# ./data/familyguard.db if you don't want the /app/... Docker default
node src/server.js
```

This needs a C/C++ toolchain available for `npm ci` to compile
`better-sqlite3`'s native module the first time (`build-essential`/`python3`
on Debian/Ubuntu, Xcode command line tools on macOS). If that's not
available, use Option A instead — the Docker build stage already has it.

To keep it running after you log out, use a process manager such as `pm2`
or a systemd unit rather than a bare `node` process:

```ini
# /etc/systemd/system/family-guard-backend.service
[Unit]
Description=Family Guard backend
After=network.target

[Service]
WorkingDirectory=/opt/family-guard/backend
EnvironmentFile=/opt/family-guard/backend/.env
ExecStart=/usr/bin/node src/server.js
Restart=on-failure
User=familyguard

[Install]
WantedBy=multi-user.target
```

```bash
sudo systemctl enable --now family-guard-backend
```

## Backing up the database

If you're running the backend via `start-server.bat`/`start-server.sh`
(see the main README), this already happens automatically: every time you
start the server, it copies the current database into `backend/backups/`
with a timestamp first, and keeps the most recent 10 copies. Nothing to do
there — this section is for the Docker/manual cases, or for restoring one
of those automatic backups.

The entire backend's state is the one SQLite file. To back it up by hand:

```bash
# Docker: copy the file out of the volume
docker compose exec backend sh -c 'cat /app/data/familyguard.db' > backup-$(date +%F).db

# Plain Node: it's already a file on disk
cp data/familyguard.db backup-$(date +%F).db
```

Restoring is the reverse: stop the backend, put the backup file back at
`DB_PATH`, start it again.

## Updating the apps to point at your server

- Child app: `DevicePrefs.serverBaseUrl`, set during the pairing flow in
  `SetupActivity` (currently hardcoded to the emulator default — expose a
  settings field or change the default before building a release APK).
- Parent app: `ParentPrefs.serverBaseUrl`, same situation in `LoginActivity`.

Both must point at the same server for a device to pair successfully.
