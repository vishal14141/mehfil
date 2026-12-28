# Setup notes

## Firebase and Google

1. Create a Firebase project and Android app with package `com.mehfil.app`.
2. Enable Google as the only sign-in provider.
3. Put the Web client ID in backend `GOOGLE_CLIENT_ID` and Android `GOOGLE_WEB_CLIENT_ID`.
4. Set `ALLOW_DEV_GOOGLE_AUTH=false` in production.

## FCM

Add `google-services.json` and the Google services Gradle plugin when you are ready to send push notifications. The backend already stores FCM tokens at `POST /fcm/token`.

## Object storage

Logo, poster, and profile image URLs are stored as strings. Point them at your object storage bucket in production.
