# MEHFIL

Premium social Adda and entertainment ecosystem. MEHFIL is a live social platform for rooms, chat, voice, gifts, effects, VIP, and rewards. It is not a Ludo application.

## What is included

- Native Android app in `android/` (Kotlin, Jetpack Compose, Material 3, Hilt, Room, Retrofit, Socket.IO, WebRTC)
- NestJS backend in `backend/`
- PostgreSQL schema in `database/schema.sql`
- API, WebSocket, architecture, and testing docs in `docs/`

## Run locally

1. Start PostgreSQL and Redis.
2. Create the database:

```bash
sudo -u postgres psql -c "CREATE USER mehfil WITH PASSWORD 'mehfil_dev' SUPERUSER;"
sudo -u postgres psql -c "CREATE DATABASE mehfil OWNER mehfil;"
```

3. Start the backend:

```bash
cd backend
npm install
npm run build
npm run start:prod
```

The API listens on port `3847`.

4. Open the Android project in Android Studio, or build from the command line:

```bash
cd android
./gradlew assembleDebug
```

Debug APK: `android/app/build/outputs/apk/debug/app-debug.apk`

The emulator talks to the backend at `http://10.0.2.2:3847`.

## Test on a phone

1. Download `dist/MEHFIL-debug.apk`.
2. Install it on the phone and allow installs from the browser or Files app.
3. Start the backend on a computer that is on the same Wi-Fi as the phone.
4. On the login screen, set Backend URL to `http://YOUR_COMPUTER_LAN_IP:3847`.
5. Tap Continue with Google and pick a local Google account.

On a Mac, start the backend with:

```bash
chmod +x scripts/start-mac.sh
./scripts/start-mac.sh
```

Then open `http://YOUR_MAC_IP:3847/health` in the phone browser. If that page does not load, the app cannot connect either. Allow incoming connections for Node in the macOS firewall.

## Google login

MEHFIL uses Google accounts only. There is no OTP, phone, SMS, or password login.

For production, set `GOOGLE_CLIENT_ID` on the backend and `GOOGLE_WEB_CLIENT_ID` in the Android build, then add Firebase / Credential Manager configuration.

Until those IDs exist, the login screen still shows **Continue with Google** and opens a local Google-account picker. That fallback creates real backend accounts from Google UID, email, and display name. It never stores a Google password.

## Release artifacts

```bash
cd android
./gradlew assembleRelease bundleRelease
```

- Release APK: `android/app/build/outputs/apk/release/app-release.apk`
- App Bundle: `android/app/build/outputs/bundle/release/app-release.aab`

The included `mehfil-release.jks` is a local signing key for this project. Replace it before publishing.

## Future games

Game modules register through `backend/src/games/game-module.ts`. No games are enabled in this release.
