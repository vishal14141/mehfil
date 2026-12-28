# Database

PostgreSQL schema: `database/schema.sql`
Seed catalogs: `database/seed.sql`

Google UID is unique on `users.google_uid` and `google_accounts.google_uid`.

Wallet writes lock the wallet row and require a unique `idempotency_key`. Gift sends debit the sender, credit 40% earnings to the recipient, and update daily, weekly, and monthly leaderboards in one transaction.
