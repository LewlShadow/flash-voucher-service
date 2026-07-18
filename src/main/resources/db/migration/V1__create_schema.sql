CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Campaigns
CREATE TABLE campaigns (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name           VARCHAR(100) NOT NULL UNIQUE,
    total_capacity INT          NOT NULL CHECK (total_capacity > 0),
    claimed_count  INT          NOT NULL DEFAULT 0,
    status         VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Users (mocked)
CREATE TABLE users (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name           VARCHAR(100) NOT NULL,
    loyalty_points INT          NOT NULL DEFAULT 0 CHECK (loyalty_points >= 0),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Vouchers (pre-generated per campaign)
CREATE TABLE vouchers (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(100) NOT NULL UNIQUE,
    campaign_id UUID         NOT NULL REFERENCES campaigns(id),
    status      VARCHAR(20)  NOT NULL DEFAULT 'AVAILABLE',
    claimed_at  TIMESTAMPTZ
);

CREATE INDEX idx_vouchers_campaign_status ON vouchers(campaign_id, status);

-- Claims
CREATE TABLE claims (
    id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID         NOT NULL REFERENCES users(id),
    campaign_id  UUID         NOT NULL REFERENCES campaigns(id),
    voucher_id   UUID         REFERENCES vouchers(id),
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    reason       VARCHAR(255),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    processed_at TIMESTAMPTZ,
    CONSTRAINT uq_user_campaign UNIQUE (user_id, campaign_id)
);

CREATE INDEX idx_claims_status ON claims(status);
