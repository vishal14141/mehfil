# MEHFIL Socket.IO

Connect to `http://127.0.0.1:3847` with `auth: { token }`.

## Client to server

- `join_adda` `{ addaId, password?, eventId }`
- `leave_adda` `{ addaId }`
- `send_message` `{ addaId, text, mentions, eventId }`
- `send_gift` `{ addaId, recipientId, giftId, quantity, eventId }`
- `mic_request` `{ addaId }` — members queue; hosts, admins, and moderators sit immediately
- `mic_leave` `{ addaId }`
- `mic_accepted` `{ addaId, userId, slot? }`
- `mic_rejected` `{ addaId, userId }`
- `mic_muted` `{ addaId, muted, userId? }` — `userId` is a moderator mute
- `mic_unmuted` `{ addaId, userId? }`
- `mic_remove` `{ addaId, userId }`
- `mic_unlock` `{ addaId }`
- `room_announcement` `{ addaId, text }`
- `user_banned` `{ addaId, userId, reason? }`
- `webrtc_offer`, `webrtc_answer`, `webrtc_ice` `{ addaId, targetUserId, sdp | candidate }`

## Server to client

- `user_connected`
- `member_joined`, `member_left`
- `receive_message`, `receive_gift`
- `play_entry_effect`
- `room_announcement`, `room_updated`, `user_banned`
- `room_snapshot` — seats, requests, members, chat history, announcement, role
- `mic_request`, `mic_accepted`, `mic_rejected`, `mic_muted`, `mic_unmuted`
- `error_event`

Hosts are seated on the first open microphone when they join. Members hear seated speakers through the WebRTC relay. Duplicate `eventId` values are ignored through `processed_events`.
