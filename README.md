# Family Guard — parental control system (prototype)

An original parental-control system: a Child app, a Parent app, and a backend
API. It is **not** a copy of any existing product's code, UI, or branding —
own name, own data model, own flows.

## What's included

| Part | Tech | Status |
|---|---|---|
| `backend/` | Node.js + Express + SQLite | **Working** — tested end-to-end (register → pair → sync) |
| `child-app/` | Android (Kotlin) | Core logic implemented; several UI bindings left as `// TODO` for you to wire up in Android Studio |
| `parent-app/` | Android (Kotlin) | Core logic implemented; same UI-wiring status |

## Features implemented

- **Screen time**: daily limit, bedtime window, instant-block switch, per-app usage pulled from Android's own `UsageStatsManager`
- **App management**: installed-app list, block specific apps (via an Accessibility Service that returns to the home screen when a blocked app opens), new-install alerts
- **Location**: periodic location reporting, geofences with arrive/leave alerts (haversine-based, computed server-side)
- **Website rules**: domain allow/block list + browsing-history log (the child app would feed this from a browser extension or VPN-based DNS log — not built here, see "Not built" below)

## Deliberately not built

I didn't implement remote camera access, screen mirroring, or live microphone
audio. On a device used by a minor, those are the features that turn a
transparency tool into surveillance software, and several (recording without
consent, in particular) carry real legal risk in India and elsewhere
regardless of who the device belongs to. If you want visibility into what the
child is doing, the usage/app/location/website data above already covers the
same questions most parents are actually trying to answer.

## Design choice: disclosure

The child app shows a **persistent, non-dismissable notification** the whole
time monitoring is active, and a Status screen the child can open any time
that states in plain language what is shared and with whom, plus an unpair
button. This is intentional — keep it. A hidden tracker on a family member's
phone is legally and ethically a different thing from a disclosed family
safety tool, even when you own the device.

## Running the backend

**One click, every time:** double-click **`start-server.bat`** (Windows) or
**`start-server.sh`** (macOS/Linux) in the repo's root folder. It installs
dependencies the first time only, backs up the current database to
`backend/backups/` before every start, prints the LAN address(es) to type
into the apps' "Server address" field, then starts the server. Leave that
window open while you're using the apps; closing it stops the server. Run
it again any time — on Windows, right-click it and "Pin to Start"/"Create
shortcut" → move the shortcut to your Desktop or into
`shell:startup` (Win+R → paste that → Enter) if you want it to launch
automatically whenever you log into the laptop.

Manually, without the script:
```bash
cd backend
npm install
npm start          # listens on :4000
```

Env vars (optional, see `.env`): `PORT`, `DB_PATH`, `JWT_SECRET`,
`SEED_PARENT_EMAIL`, `SEED_PARENT_PASSWORD`.

On first run, the backend seeds one parent account (`Veere.official199@gmail.com`
/ `202701` by default — see `backend/.env.example`) so the parent app logs in
immediately; the login screen is pre-filled with it. Change or disable this
in `.env` before deploying anywhere this account shouldn't exist.

Quick smoke test:
```bash
curl -X POST localhost:4000/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"you@example.com","password":"somethingLong"}'
```

To run it as a real, always-on server (Docker image with persistent
storage, HTTPS, systemd, backups) rather than a one-off local process, see
[`DEPLOYMENT.md`](DEPLOYMENT.md).

## Opening the Android projects

Each of `child-app/` and `parent-app/` is a standalone Gradle project —
open each one in Android Studio (Koala+ recommended) and let it sync.

Both apps point at `http://10.0.2.2:4000/` by default, which is the special
address an Android **emulator** uses to reach `localhost` on your dev
machine. For a real child phone + real parent phone, you'll need to either:
- run the backend on a server/VPS with a real domain and HTTPS, and change
  `DevicePrefs.serverBaseUrl` / `ParentPrefs.serverBaseUrl` to that URL, or
- run it on your home network and use your computer's LAN IP (only works
  while both phones are on the same Wi-Fi).

## Auto-update

Every push to `main` that builds successfully publishes both debug APKs as a
GitHub Release (see `.github/workflows/android.yml`), tagged `build-<n>`
where `<n>` is that build's `versionCode`. Both apps check this release on
every launch (`update/UpdateChecker.kt` in each app) and, if it's newer than
the installed version, show an "Update available" dialog. Tapping **Update**
downloads the new APK and opens the system installer.

Android has no mechanism for a normal sideloaded app to silently replace
itself — installing an update always needs that one tap on the system
installer (and, the first time, granting "install unknown apps" for the
app). That one tap is as automatic as this gets without rooting the phone or
making it a device-owner/MDM app, which this project deliberately isn't.

## What's stubbed vs. what's real

The **backend is fully functional** — every endpoint works and was tested.

The **Android apps are fully wired up** — every screen in both apps (login,
child list, pairing, dashboard, app rules, location/geofences, status/unpair)
is bound to the backend and builds/lints clean in CI for both `child-app`
and `parent-app`. What's still manual, by design: granting the runtime
permissions and enabling the Accessibility Service on the child phone (these
are the OS's own consent screens and can't be skipped), and, per the
"Auto-update" section above, tapping Install when an update is offered.

## Suggested next steps

1. `npm install && npm start` the backend, confirm `/health` responds.
2. Open `parent-app` in Android Studio, run it on an emulator, register an
   account, create a child profile, generate a pairing code.
3. Open `child-app` on a second emulator (or real device on the same
   network), enter the code, grant permissions when prompted.
4. Wire up the remaining RecyclerView/TextView bindings (marked `// TODO`)
   screen by screen, testing against the real backend as you go.
5. Before using this on an actual child's phone: tell them what it does, in
   the same terms the Status screen uses. Consider making that conversation
   non-negotiable before any device leaves pairing mode.
