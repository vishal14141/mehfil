# MEHFIL Socket.IO

Connect to `http://127.0.0.1:3847` with `auth: { token }`.

## Client to server

- `join_adda` `{ addaId, eventId }`
- `leave_adda` `{ addaId }`
- `send_message` `{ addaId, text, mentions, eventId }`
- `send_gift` `{ addaId, recipientId, giftId, quantity, eventId }`
- `mic_request`, `mic_accepted`, `mic_rejected`, `mic_muted`, `mic_unmuted`, `mic_remove`, `mic_unlock`
- `room_announcement`
- `user_banned`
- `webrtc_offer`, `webrtc_answer`, `webrtc_ice`

## Server to client

- `user_connected`, `user_disconnected`
- `member_joined`, `member_left`
- `receive_message`, `receive_gift`
- `play_entry_effect`
- `room_announcement`, `room_updated`, `user_banned`
- `room_snapshot`
- `error_event`

Duplicate `eventId` values are ignored through `processed_events`.
