# Testing

## Backend

```bash
cd backend
npm test
```

Covered: ID generation, XP levels, period keys, wallet amount validation, health payload.

## Android

```bash
cd android
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

Unit tests cover navigation route builders. The Compose UI test checks that login exposes only Continue with Google.

## Manual room check

1. Start PostgreSQL, Redis, and the backend.
2. Install the debug APK on an emulator.
3. Continue with Google and pick a local Google account.
4. Open a seeded Adda, enter the room, send chat, request mic, and send a gift.
