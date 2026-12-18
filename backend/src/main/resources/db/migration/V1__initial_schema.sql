-- V1: Initial schema

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- users
CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email           VARCHAR(255) NOT NULL UNIQUE,
    email_verified  BOOLEAN NOT NULL DEFAULT FALSE,
    display_name    VARCHAR(255),
    avatar_url      TEXT,
    password_hash   VARCHAR(255),
    google_sub      VARCHAR(255) UNIQUE,
    locale          VARCHAR(10) DEFAULT 'en',
    timezone        VARCHAR(50) DEFAULT 'UTC',
    storage_used_bytes BIGINT NOT NULL DEFAULT 0,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    is_admin        BOOLEAN NOT NULL DEFAULT FALSE,
    last_login_at   TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at      TIMESTAMPTZ
);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_google_sub ON users(google_sub) WHERE google_sub IS NOT NULL;

-- roles
CREATE TABLE roles (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(50) NOT NULL UNIQUE,
    description TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- user_roles
CREATE TABLE user_roles (
    user_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id    UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    granted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    granted_by UUID REFERENCES users(id),
    PRIMARY KEY (user_id, role_id)
);
CREATE INDEX idx_user_roles_user ON user_roles(user_id);

-- sessions
CREATE TABLE sessions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    refresh_token   VARCHAR(512) NOT NULL UNIQUE,
    device_info     JSONB,
    ip_address      VARCHAR(45),
    user_agent      TEXT,
    expires_at      TIMESTAMPTZ NOT NULL,
    revoked_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_sessions_user ON sessions(user_id);
CREATE INDEX idx_sessions_refresh ON sessions(refresh_token);
CREATE INDEX idx_sessions_expires ON sessions(expires_at);

-- files
CREATE TABLE files (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    original_name       VARCHAR(512) NOT NULL,
    content_type        VARCHAR(127) NOT NULL,
    size_bytes          BIGINT NOT NULL,
    gcs_bucket          VARCHAR(255) NOT NULL,
    gcs_object_key      TEXT NOT NULL,
    checksum_sha256     VARCHAR(64),
    page_count          INTEGER,
    is_encrypted        BOOLEAN NOT NULL DEFAULT FALSE,
    scan_status         VARCHAR(20) DEFAULT 'PENDING',
    metadata            JSONB,
    expires_at          TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at          TIMESTAMPTZ
);
CREATE INDEX idx_files_user ON files(user_id);
CREATE INDEX idx_files_expires ON files(expires_at) WHERE expires_at IS NOT NULL;
CREATE INDEX idx_files_gcs_key ON files(gcs_object_key);

-- file_versions
CREATE TABLE file_versions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    file_id         UUID NOT NULL REFERENCES files(id) ON DELETE CASCADE,
    version_number  INTEGER NOT NULL,
    gcs_object_key  TEXT NOT NULL,
    size_bytes      BIGINT NOT NULL,
    checksum_sha256 VARCHAR(64),
    created_by_job  UUID,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (file_id, version_number)
);
CREATE INDEX idx_file_versions_file ON file_versions(file_id);

-- processing_jobs
CREATE TABLE processing_jobs (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    correlation_id          UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    user_id                 UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    operation               VARCHAR(64) NOT NULL,
    state                   VARCHAR(20) NOT NULL DEFAULT 'CREATED',
    priority                INTEGER NOT NULL DEFAULT 5,
    input_file_ids          UUID[] NOT NULL,
    output_file_id          UUID REFERENCES files(id),
    parameters              JSONB NOT NULL DEFAULT '{}',
    error_code              VARCHAR(64),
    error_message           TEXT,
    retry_count             INTEGER NOT NULL DEFAULT 0,
    max_retries             INTEGER NOT NULL DEFAULT 3,
    worker_id               VARCHAR(255),
    pubsub_message_id       VARCHAR(255),
    queued_at               TIMESTAMPTZ,
    processing_started_at   TIMESTAMPTZ,
    processing_ended_at     TIMESTAMPTZ,
    expires_at              TIMESTAMPTZ,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_jobs_user ON processing_jobs(user_id);
CREATE INDEX idx_jobs_state ON processing_jobs(state);
CREATE INDEX idx_jobs_correlation ON processing_jobs(correlation_id);
CREATE INDEX idx_jobs_created ON processing_jobs(created_at DESC);
CREATE INDEX idx_jobs_expires ON processing_jobs(expires_at) WHERE expires_at IS NOT NULL;

-- job_events
CREATE TABLE job_events (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id      UUID NOT NULL REFERENCES processing_jobs(id) ON DELETE CASCADE,
    event_type  VARCHAR(64) NOT NULL,
    from_state  VARCHAR(20),
    to_state    VARCHAR(20),
    payload     JSONB,
    worker_id   VARCHAR(255),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_job_events_job ON job_events(job_id);
CREATE INDEX idx_job_events_occurred ON job_events(occurred_at DESC);

-- subscriptions
CREATE TABLE subscriptions (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                 UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    plan                    VARCHAR(50) NOT NULL,
    status                  VARCHAR(20) NOT NULL,
    stripe_customer_id      VARCHAR(255),
    stripe_sub_id           VARCHAR(255) UNIQUE,
    current_period_start    TIMESTAMPTZ,
    current_period_end      TIMESTAMPTZ,
    cancel_at_period_end    BOOLEAN NOT NULL DEFAULT FALSE,
    trial_end_at            TIMESTAMPTZ,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_subscriptions_user ON subscriptions(user_id);
CREATE INDEX idx_subscriptions_stripe ON subscriptions(stripe_sub_id);
CREATE INDEX idx_subscriptions_period_end ON subscriptions(current_period_end);

-- usage_records
CREATE TABLE usage_records (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    subscription_id     UUID REFERENCES subscriptions(id),
    operation           VARCHAR(64) NOT NULL,
    input_size_bytes    BIGINT,
    output_size_bytes   BIGINT,
    processing_ms       INTEGER,
    recorded_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_usage_user_month ON usage_records(user_id, recorded_at DESC);

-- audit_events
CREATE TABLE audit_events (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id      UUID REFERENCES users(id),
    actor_type    VARCHAR(20) NOT NULL DEFAULT 'USER',
    action        VARCHAR(128) NOT NULL,
    resource_type VARCHAR(64),
    resource_id   UUID,
    ip_address    VARCHAR(45),
    user_agent    TEXT,
    outcome       VARCHAR(20) NOT NULL,
    payload       JSONB,
    occurred_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_audit_actor ON audit_events(actor_id);
CREATE INDEX idx_audit_occurred ON audit_events(occurred_at DESC);
CREATE INDEX idx_audit_resource ON audit_events(resource_type, resource_id);

-- share_links
CREATE TABLE share_links (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    file_id     UUID NOT NULL REFERENCES files(id) ON DELETE CASCADE,
    created_by  UUID NOT NULL REFERENCES users(id),
    token       VARCHAR(64) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ,
    max_uses    INTEGER,
    use_count   INTEGER NOT NULL DEFAULT 0,
    password_hash VARCHAR(255),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_share_links_token ON share_links(token);
CREATE INDEX idx_share_links_file ON share_links(file_id);

-- notifications
CREATE TABLE notifications (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type        VARCHAR(64) NOT NULL,
    title       VARCHAR(255) NOT NULL,
    body        TEXT,
    metadata    JSONB,
    read_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_notifications_user ON notifications(user_id, created_at DESC);
CREATE INDEX idx_notifications_unread ON notifications(user_id) WHERE read_at IS NULL;

-- plans
CREATE TABLE plans (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name                VARCHAR(50) NOT NULL UNIQUE,
    display_name        VARCHAR(100) NOT NULL,
    price_monthly       INTEGER,
    price_yearly        INTEGER,
    max_file_size_bytes BIGINT NOT NULL,
    max_files_per_job   INTEGER NOT NULL,
    max_jobs_per_day    INTEGER NOT NULL,
    max_storage_bytes   BIGINT NOT NULL,
    ocr_enabled         BOOLEAN NOT NULL DEFAULT FALSE,
    api_access          BOOLEAN NOT NULL DEFAULT FALSE,
    priority            INTEGER NOT NULL DEFAULT 5,
    is_active           BOOLEAN NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
