-- MEHFIL PostgreSQL schema
-- Google UID is the unique authentication identifier.

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    mehfil_id VARCHAR(16) NOT NULL UNIQUE,
    google_uid VARCHAR(128) NOT NULL UNIQUE,
    email VARCHAR(320) NOT NULL,
    display_name VARCHAR(80) NOT NULL,
    photo_url TEXT,
    username VARCHAR(32) NOT NULL UNIQUE,
    country VARCHAR(64) NOT NULL DEFAULT 'India',
    bio VARCHAR(240) NOT NULL DEFAULT '',
    level INT NOT NULL DEFAULT 1 CHECK (level >= 1),
    xp INT NOT NULL DEFAULT 0 CHECK (xp >= 0),
    vip_level INT NOT NULL DEFAULT 0 CHECK (vip_level BETWEEN 0 AND 5),
    equipped_entry_effect_id VARCHAR(64),
    equipped_chat_effect_id VARCHAR(64),
    equipped_username_effect_id VARCHAR(64),
    equipped_bubble_effect_id VARCHAR(64),
    fcm_token TEXT,
    notification_prefs JSONB NOT NULL DEFAULT '{"friendRequests":true,"roomInvitations":true,"gifts":true,"levelUp":true,"vip":true,"rewards":true,"system":true}'::jsonb,
    last_login_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS google_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    google_uid VARCHAR(128) NOT NULL UNIQUE,
    email VARCHAR(320) NOT NULL,
    display_name VARCHAR(80),
    photo_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS user_profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    username VARCHAR(32) NOT NULL,
    photo_url TEXT,
    country VARCHAR(64) NOT NULL,
    bio VARCHAR(240) NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS wallets (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    coins BIGINT NOT NULL DEFAULT 0 CHECK (coins >= 0),
    diamonds BIGINT NOT NULL DEFAULT 0 CHECK (diamonds >= 0),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS wallet_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    amount BIGINT NOT NULL,
    currency VARCHAR(16) NOT NULL CHECK (currency IN ('coins', 'diamonds')),
    direction VARCHAR(8) NOT NULL CHECK (direction IN ('credit', 'debit')),
    reason VARCHAR(64) NOT NULL,
    reference_id VARCHAR(64),
    idempotency_key VARCHAR(80) NOT NULL UNIQUE,
    balance_after BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS friends (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    friend_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, friend_id),
    CHECK (user_id <> friend_id)
);

CREATE TABLE IF NOT EXISTS friend_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    from_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    to_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(16) NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'accepted', 'rejected', 'cancelled')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (from_user_id <> to_user_id)
);

CREATE TABLE IF NOT EXISTS blocked_users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    blocked_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, blocked_user_id)
);

CREATE TABLE IF NOT EXISTS addas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    adda_id VARCHAR(16) NOT NULL UNIQUE,
    name VARCHAR(48) NOT NULL,
    logo_url TEXT,
    poster_url TEXT,
    description VARCHAR(400) NOT NULL DEFAULT '',
    country VARCHAR(64) NOT NULL,
    language VARCHAR(32) NOT NULL,
    topics TEXT[] NOT NULL DEFAULT '{}',
    category VARCHAR(32) NOT NULL,
    is_private BOOLEAN NOT NULL DEFAULT false,
    password_hash TEXT,
    capacity INT NOT NULL DEFAULT 50 CHECK (capacity BETWEEN 8 AND 500),
    mic_capacity INT NOT NULL DEFAULT 15 CHECK (mic_capacity BETWEEN 4 AND 15),
    unlocked_mic_slots INT NOT NULL DEFAULT 5 CHECK (unlocked_mic_slots BETWEEN 1 AND 15),
    level INT NOT NULL DEFAULT 1,
    is_featured BOOLEAN NOT NULL DEFAULT false,
    is_trending BOOLEAN NOT NULL DEFAULT false,
    pinned_until TIMESTAMPTZ,
    owner_id UUID NOT NULL REFERENCES users(id),
    announcement VARCHAR(280) NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS adda_roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    adda_id UUID NOT NULL REFERENCES addas(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role VARCHAR(16) NOT NULL CHECK (role IN ('owner', 'admin', 'moderator', 'member', 'visitor')),
    UNIQUE (adda_id, user_id)
);

CREATE TABLE IF NOT EXISTS adda_members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    adda_id UUID NOT NULL REFERENCES addas(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role VARCHAR(16) NOT NULL DEFAULT 'member' CHECK (role IN ('owner', 'admin', 'moderator', 'member', 'visitor')),
    joined_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_visited_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (adda_id, user_id)
);

CREATE TABLE IF NOT EXISTS adda_settings (
    adda_id UUID PRIMARY KEY REFERENCES addas(id) ON DELETE CASCADE,
    allow_guest_chat BOOLEAN NOT NULL DEFAULT true,
    allow_gift_effects BOOLEAN NOT NULL DEFAULT true,
    require_approval BOOLEAN NOT NULL DEFAULT false,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS adda_join_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    adda_id UUID NOT NULL REFERENCES addas(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(16) NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'accepted', 'rejected')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (adda_id, user_id)
);

CREATE TABLE IF NOT EXISTS room_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    adda_id UUID NOT NULL REFERENCES addas(id) ON DELETE CASCADE,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    kind VARCHAR(24) NOT NULL DEFAULT 'text' CHECK (kind IN ('text', 'gift', 'system', 'announcement', 'entry')),
    body VARCHAR(500) NOT NULL,
    mentions UUID[] NOT NULL DEFAULT '{}',
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    client_event_id VARCHAR(80),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (adda_id, client_event_id)
);

CREATE TABLE IF NOT EXISTS room_announcements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    adda_id UUID NOT NULL REFERENCES addas(id) ON DELETE CASCADE,
    author_id UUID NOT NULL REFERENCES users(id),
    body VARCHAR(280) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS room_invitations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    adda_id UUID NOT NULL REFERENCES addas(id) ON DELETE CASCADE,
    from_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    to_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(16) NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'accepted', 'rejected')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS gifts (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(64) NOT NULL,
    image_key VARCHAR(64) NOT NULL,
    animation_key VARCHAR(64) NOT NULL,
    price INT NOT NULL CHECK (price > 0),
    category VARCHAR(32) NOT NULL,
    rarity VARCHAR(16) NOT NULL,
    vip_required INT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS gift_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    adda_id UUID NOT NULL REFERENCES addas(id) ON DELETE CASCADE,
    sender_id UUID NOT NULL REFERENCES users(id),
    recipient_id UUID NOT NULL REFERENCES users(id),
    gift_id VARCHAR(64) NOT NULL REFERENCES gifts(id),
    quantity INT NOT NULL DEFAULT 1 CHECK (quantity BETWEEN 1 AND 99),
    total_price INT NOT NULL,
    idempotency_key VARCHAR(80) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS entry_effects (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(64) NOT NULL,
    category VARCHAR(32) NOT NULL,
    rarity VARCHAR(16) NOT NULL,
    unlock_requirement VARCHAR(80) NOT NULL,
    price INT NOT NULL DEFAULT 0,
    animation_key VARCHAR(64) NOT NULL,
    preview_key VARCHAR(64) NOT NULL
);

CREATE TABLE IF NOT EXISTS chat_effects (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(64) NOT NULL,
    kind VARCHAR(24) NOT NULL CHECK (kind IN ('username', 'bubble', 'background', 'highlight')),
    rarity VARCHAR(16) NOT NULL,
    unlock_requirement VARCHAR(80) NOT NULL,
    price INT NOT NULL DEFAULT 0,
    preview_key VARCHAR(64) NOT NULL
);

CREATE TABLE IF NOT EXISTS user_inventory (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    item_type VARCHAR(24) NOT NULL CHECK (item_type IN ('entry_effect', 'chat_effect', 'gift', 'badge')),
    item_id VARCHAR(64) NOT NULL,
    equipped BOOLEAN NOT NULL DEFAULT false,
    acquired_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, item_type, item_id)
);

CREATE TABLE IF NOT EXISTS user_levels (
    level INT PRIMARY KEY,
    xp_required INT NOT NULL,
    title VARCHAR(32) NOT NULL
);

CREATE TABLE IF NOT EXISTS achievements (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(64) NOT NULL,
    description VARCHAR(200) NOT NULL,
    xp_reward INT NOT NULL DEFAULT 0,
    coin_reward INT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS user_achievements (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    achievement_id VARCHAR(64) NOT NULL REFERENCES achievements(id),
    unlocked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, achievement_id)
);

CREATE TABLE IF NOT EXISTS vip_memberships (
    level INT PRIMARY KEY CHECK (level BETWEEN 1 AND 5),
    name VARCHAR(32) NOT NULL,
    price_diamonds INT NOT NULL,
    benefits JSONB NOT NULL
);

CREATE TABLE IF NOT EXISTS user_vip (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    level INT NOT NULL REFERENCES vip_memberships(level),
    expires_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reporter_id UUID NOT NULL REFERENCES users(id),
    target_type VARCHAR(16) NOT NULL CHECK (target_type IN ('user', 'adda', 'message')),
    target_id VARCHAR(64) NOT NULL,
    reason VARCHAR(64) NOT NULL,
    details VARCHAR(400) NOT NULL DEFAULT '',
    status VARCHAR(16) NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'reviewing', 'resolved', 'dismissed')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS banned_users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    adda_id UUID NOT NULL REFERENCES addas(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    banned_by UUID NOT NULL REFERENCES users(id),
    reason VARCHAR(200) NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (adda_id, user_id)
);

CREATE TABLE IF NOT EXISTS notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type VARCHAR(32) NOT NULL,
    title VARCHAR(80) NOT NULL,
    body VARCHAR(240) NOT NULL,
    payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    read BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS leaderboards (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    adda_id UUID NOT NULL REFERENCES addas(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    period VARCHAR(16) NOT NULL CHECK (period IN ('daily', 'weekly', 'monthly')),
    period_key VARCHAR(16) NOT NULL,
    gift_earnings BIGINT NOT NULL DEFAULT 0,
    UNIQUE (adda_id, user_id, period, period_key)
);

CREATE TABLE IF NOT EXISTS shop_products (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(64) NOT NULL,
    description VARCHAR(240) NOT NULL,
    price INT NOT NULL CHECK (price > 0),
    category VARCHAR(32) NOT NULL,
    image_key VARCHAR(64) NOT NULL
);

CREATE TABLE IF NOT EXISTS purchases (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id),
    adda_id UUID REFERENCES addas(id),
    product_id VARCHAR(64) NOT NULL,
    product_kind VARCHAR(24) NOT NULL,
    price INT NOT NULL,
    idempotency_key VARCHAR(80) NOT NULL UNIQUE,
    status VARCHAR(16) NOT NULL DEFAULT 'completed',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS daily_rewards (
    day_index INT PRIMARY KEY CHECK (day_index BETWEEN 1 AND 7),
    coins INT NOT NULL,
    xp INT NOT NULL
);

CREATE TABLE IF NOT EXISTS reward_claims (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    reward_type VARCHAR(32) NOT NULL,
    reward_key VARCHAR(32) NOT NULL,
    coins INT NOT NULL DEFAULT 0,
    xp INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, reward_type, reward_key)
);

CREATE TABLE IF NOT EXISTS reward_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(80) NOT NULL,
    coins INT NOT NULL DEFAULT 0,
    xp INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mic_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    adda_id UUID NOT NULL REFERENCES addas(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(16) NOT NULL DEFAULT 'pending',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS processed_events (
    event_id VARCHAR(80) PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_users_google_uid ON users(google_uid);
CREATE INDEX IF NOT EXISTS idx_users_username ON users(username);
CREATE INDEX IF NOT EXISTS idx_addas_category ON addas(category);
CREATE INDEX IF NOT EXISTS idx_addas_country ON addas(country);
CREATE INDEX IF NOT EXISTS idx_addas_language ON addas(language);
CREATE INDEX IF NOT EXISTS idx_addas_trending ON addas(is_trending, is_featured, pinned_until);
CREATE INDEX IF NOT EXISTS idx_adda_members_user ON adda_members(user_id, last_visited_at DESC);
CREATE INDEX IF NOT EXISTS idx_room_messages_adda ON room_messages(adda_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_gift_tx_adda ON gift_transactions(adda_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_leaderboards_lookup ON leaderboards(adda_id, period, period_key, gift_earnings DESC);
CREATE INDEX IF NOT EXISTS idx_notifications_user ON notifications(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_friend_requests_to ON friend_requests(to_user_id, status);
CREATE INDEX IF NOT EXISTS idx_wallet_tx_user ON wallet_transactions(user_id, created_at DESC);

ALTER TABLE addas DROP CONSTRAINT IF EXISTS addas_mic_capacity_check;
ALTER TABLE addas DROP CONSTRAINT IF EXISTS addas_unlocked_mic_slots_check;
ALTER TABLE addas ADD CONSTRAINT addas_mic_capacity_check CHECK (mic_capacity BETWEEN 4 AND 15);
ALTER TABLE addas ADD CONSTRAINT addas_unlocked_mic_slots_check CHECK (unlocked_mic_slots BETWEEN 1 AND 15);
ALTER TABLE addas ALTER COLUMN mic_capacity SET DEFAULT 15;
ALTER TABLE addas ALTER COLUMN unlocked_mic_slots SET DEFAULT 5;
UPDATE addas SET mic_capacity = 15 WHERE mic_capacity < 15;
