# MEHFIL Architecture

MEHFIL is a social entertainment platform. It is not a Ludo product. Live Adda rooms, gifts, effects, VIP, and rewards are the current modules. Future games register through `backend/src/games/game-module.ts` without changing room architecture.

## Runtime

- Android: Kotlin, Jetpack Compose, Material 3, MVVM, Hilt, Retrofit, Room, Socket.IO, WebRTC
- Backend: NestJS, PostgreSQL, Redis-ready presence, Socket.IO, JWT
- Auth: Google account only. Production verifies Google ID tokens. Local development uses a Google-style account picker that still creates accounts from Google UID, email, and display name.

## Layers

Android packages follow `com.mehfil.app`:

- `core/designsystem` shared premium UI
- `data/remote`, `data/local`, `data/repository`
- `domain/model`
- `feature/*` screens
- `navigation`, `di`, `services`

Backend modules: auth, users, adda, social, economy, progression, wallet, realtime, games.

## Authority

Wallet balances, gift prices, VIP benefits, leaderboard scores, and Adda roles are computed on the server. Clients send intent and idempotency keys only.
