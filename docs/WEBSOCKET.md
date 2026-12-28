# MEHFIL Socket.IO

Connect to `http://127.0.0.1:3847` with `auth: { token }`.

## Client to server

- `join_adda` `{ addaId, password?, eventId }`
- `leave_adda` `{ addaId }` — leave the Adda. The next visit needs a fresh microphone request.
- `room_away` `{ addaId }` — step out without leaving. The member shows offline and keeps the mic for 1 minute.
- `send_message` `{ addaId, text, mentions, eventId }`
- `send_gift` `{ addaId, recipientId, giftId, quantity, eventId }`
- `mic_request` `{ addaId }` — joining lets a member chat. The microphone still needs a request. Hosts, admins, and moderators sit immediately when a seat is free, otherwise they wait in the queue.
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

Joining does not take a microphone. Going back marks the member offline and holds their seat for 1 minute. Returning inside that visit restores the seat, or queues them if every open seat is taken. Leaving the Adda clears that microphone grant. Members hear seated speakers through the WebRTC relay. Duplicate `eventId` values are ignored through `processed_events`.
