# MEHFIL API

Base URL: `http://127.0.0.1:3847`

All routes except `/health`, `/auth/google`, and `/auth/dev-google` require `Authorization: Bearer <jwt>`.

| Method | Path | Purpose |
| --- | --- | --- |
| POST | /auth/google | Verify a Google ID token and create or restore the MEHFIL account |
| POST | /auth/dev-google | Local Google-style login used when Firebase client IDs are not configured |
| GET/PATCH | /me | Current profile |
| GET | /home | Featured, trending, popular, recommended, recent Adda |
| GET/POST | /addas | Discover or create Adda |
| GET/PATCH | /addas/:id | Detail and management |
| POST | /addas/:id/join | Join a room |
| POST | /addas/:id/request | Request private access |
| GET | /addas/:id/leaderboard?period=daily\|weekly\|monthly | Rankings |
| GET | /gifts | Gift catalog |
| POST | /gifts/send | Server-authoritative gift transaction |
| GET | /effects/entry, /effects/chat | Effect catalogs |
| POST | /effects/purchase, /effects/equip | Unlock and equip |
| GET/POST | /shop, /shop/purchase | Adda shop |
| GET/POST | /friends... | Friends, requests, block |
| GET | /inbox | Requests, invitations, notifications, reports |
| GET | /vip, POST /vip/purchase | VIP membership |
| GET | /rewards, POST /rewards/daily | Daily rewards |
| POST | /reports | File a report |
