CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS "citext";

CREATE TABLE cities (
    id SMALLINT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    country_code CHAR(2) NOT NULL DEFAULT 'IN',
    is_launch_city BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    phone_lookup_hash CHAR(64) NOT NULL UNIQUE,
    phone_e164 BYTEA NOT NULL,
    email CITEXT UNIQUE,
    password_hash VARCHAR(100),
    account_status VARCHAR(24) NOT NULL DEFAULT 'active'
        CHECK (account_status IN ('active', 'suspended', 'pending_deletion', 'deleted')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_login_at TIMESTAMPTZ,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE otp_verifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id),
    phone_lookup_hash CHAR(64) NOT NULL,
    purpose VARCHAR(20) NOT NULL CHECK (purpose IN ('signup', 'login', 'phone_change')),
    code_hash CHAR(64) NOT NULL,
    attempts SMALLINT NOT NULL DEFAULT 0,
    expires_at TIMESTAMPTZ NOT NULL,
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_otp_phone_created ON otp_verifications (phone_lookup_hash, created_at DESC);

CREATE TABLE auth_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id),
    refresh_token_hash CHAR(64) NOT NULL UNIQUE,
    device_id VARCHAR(100),
    ip_address INET,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE age_verifications (
    user_id UUID PRIMARY KEY REFERENCES users(id),
    date_of_birth BYTEA NOT NULL,
    method VARCHAR(20) NOT NULL CHECK (method IN ('self_declared', 'document', 'third_party')),
    is_adult BOOLEAN NOT NULL,
    verified_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id),
    display_name VARCHAR(50) NOT NULL,
    bio VARCHAR(500),
    gender VARCHAR(30),
    city_id SMALLINT NOT NULL REFERENCES cities(id),
    locality VARCHAR(100),
    preferred_language CHAR(5) NOT NULL DEFAULT 'en-IN',
    is_discoverable BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE profile_photos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id),
    storage_key VARCHAR(512) NOT NULL,
    moderation_status VARCHAR(20) NOT NULL DEFAULT 'pending'
        CHECK (moderation_status IN ('pending', 'approved', 'rejected')),
    sort_order SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at TIMESTAMPTZ
);

CREATE INDEX idx_profile_photos_user_sort ON profile_photos (user_id, sort_order);

CREATE TABLE discovery_categories (
    id SMALLINT PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    label VARCHAR(100) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE user_categories (
    user_id UUID NOT NULL REFERENCES users(id),
    category_id SMALLINT NOT NULL REFERENCES discovery_categories(id),
    opted_in_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, category_id)
);

CREATE TABLE swipe_actions (
    id BIGSERIAL PRIMARY KEY,
    actor_user_id UUID NOT NULL REFERENCES users(id),
    target_user_id UUID NOT NULL REFERENCES users(id),
    category_id SMALLINT NOT NULL REFERENCES discovery_categories(id),
    action VARCHAR(20) NOT NULL CHECK (action IN ('like', 'pass', 'super_like')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_swipe_not_self CHECK (actor_user_id <> target_user_id),
    CONSTRAINT uq_swipe_actor_target_cat UNIQUE (actor_user_id, target_user_id, category_id)
);

CREATE INDEX idx_swipe_actor_created ON swipe_actions (actor_user_id, created_at);

CREATE TABLE matches (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_a_id UUID NOT NULL REFERENCES users(id),
    user_b_id UUID NOT NULL REFERENCES users(id),
    category_id SMALLINT NOT NULL REFERENCES discovery_categories(id),
    status VARCHAR(20) NOT NULL DEFAULT 'active'
        CHECK (status IN ('active', 'unmatched', 'blocked')),
    matched_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ended_at TIMESTAMPTZ,
    CONSTRAINT chk_match_pair_order CHECK (user_a_id < user_b_id),
    CONSTRAINT uq_match_pair_cat UNIQUE (user_a_id, user_b_id, category_id)
);

CREATE INDEX idx_matches_user_a_cat ON matches (user_a_id, category_id);
CREATE INDEX idx_matches_user_b_cat ON matches (user_b_id, category_id);

CREATE TABLE conversations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    match_id UUID NOT NULL UNIQUE REFERENCES matches(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    closed_at TIMESTAMPTZ
);

CREATE TABLE messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id UUID NOT NULL REFERENCES conversations(id),
    sender_user_id UUID NOT NULL REFERENCES users(id),
    body_ciphertext BYTEA,
    media_storage_key VARCHAR(512),
    moderation_status VARCHAR(20) NOT NULL DEFAULT 'clean'
        CHECK (moderation_status IN ('clean', 'flagged', 'removed')),
    sent_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at TIMESTAMPTZ
);

CREATE INDEX idx_messages_conv_sent ON messages (conversation_id, sent_at DESC);

CREATE TABLE blocks (
    id BIGSERIAL PRIMARY KEY,
    blocker_user_id UUID NOT NULL REFERENCES users(id),
    blocked_user_id UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_block_not_self CHECK (blocker_user_id <> blocked_user_id),
    CONSTRAINT uq_block_pair UNIQUE (blocker_user_id, blocked_user_id)
);

CREATE TABLE reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reporter_user_id UUID NOT NULL REFERENCES users(id),
    reported_user_id UUID NOT NULL REFERENCES users(id),
    reported_message_id UUID REFERENCES messages(id),
    reason_code VARCHAR(30) NOT NULL
        CHECK (reason_code IN ('harassment', 'spam', 'underage', 'fake_profile', 'scam', 'explicit_content', 'other')),
    details VARCHAR(1000),
    status VARCHAR(20) NOT NULL DEFAULT 'open'
        CHECK (status IN ('open', 'under_review', 'actioned', 'dismissed')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at TIMESTAMPTZ
);

CREATE INDEX idx_reports_status_created ON reports (status, created_at);

CREATE TABLE subscription_plans (
    id SMALLINT PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    price_paise INTEGER NOT NULL CHECK (price_paise >= 0),
    billing_period VARCHAR(20) NOT NULL CHECK (billing_period IN ('none', 'monthly')),
    google_play_product_id VARCHAR(100) UNIQUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id),
    plan_id SMALLINT NOT NULL REFERENCES subscription_plans(id),
    provider VARCHAR(20) NOT NULL CHECK (provider IN ('google_play', 'razorpay', 'cashfree')),
    provider_subscription_id VARCHAR(128) NOT NULL UNIQUE,
    purchase_token_ciphertext BYTEA,
    status VARCHAR(20) NOT NULL
        CHECK (status IN ('pending', 'active', 'grace_period', 'on_hold', 'cancelled', 'expired', 'revoked')),
    auto_renew BOOLEAN NOT NULL DEFAULT TRUE,
    current_period_start TIMESTAMPTZ,
    current_period_end TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uq_one_live_subscription_per_user
    ON subscriptions (user_id)
    WHERE status IN ('active', 'grace_period');

CREATE TABLE entitlements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id),
    feature_key VARCHAR(60) NOT NULL,
    source_subscription_id UUID REFERENCES subscriptions(id),
    valid_from TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    valid_until TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ
);

CREATE INDEX idx_entitlements_user_feature_active
    ON entitlements (user_id, feature_key)
    WHERE revoked_at IS NULL;

CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    actor_user_id UUID REFERENCES users(id),
    actor_type VARCHAR(20) NOT NULL CHECK (actor_type IN ('user', 'admin', 'system', 'webhook', 'ai_service')),
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id VARCHAR(64),
    ip_address INET,
    metadata JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_entity ON audit_logs (entity_type, entity_id);
CREATE INDEX idx_audit_actor_created ON audit_logs (actor_user_id, created_at);