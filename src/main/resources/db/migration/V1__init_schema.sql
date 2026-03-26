-- ============================================================
--  V1 – Initial schema
-- ============================================================

-- Roles lookup table
CREATE TABLE roles (
    id   BIGSERIAL    PRIMARY KEY,
    name VARCHAR(50)  NOT NULL UNIQUE
        CONSTRAINT chk_roles_name CHECK (name IN ('ROLE_USER','ROLE_ADMIN','ROLE_MODERATOR'))
);

-- Users
CREATE TABLE users (
    id                 BIGSERIAL     PRIMARY KEY,
    username           VARCHAR(50)   NOT NULL,
    email              VARCHAR(255)  NOT NULL,
    password_hash      TEXT          NOT NULL,
    enabled            BOOLEAN       NOT NULL DEFAULT TRUE,
    account_non_locked BOOLEAN       NOT NULL DEFAULT TRUE,
    failed_attempts    SMALLINT      NOT NULL DEFAULT 0
        CONSTRAINT chk_users_failed_attempts CHECK (failed_attempts >= 0),
    created_at         TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email    UNIQUE (email)
);

CREATE INDEX idx_users_username ON users (username);
CREATE INDEX idx_users_email    ON users (email);
CREATE INDEX idx_users_enabled  ON users (enabled);

-- User ↔ Role many-to-many
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles (id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE INDEX idx_user_roles_user_id ON user_roles (user_id);
CREATE INDEX idx_user_roles_role_id ON user_roles (role_id);

-- Audit / request log
CREATE TABLE audit_logs (
    id          BIGSERIAL     PRIMARY KEY,
    user_id     BIGINT        REFERENCES users (id) ON DELETE SET NULL,
    username    VARCHAR(50),
    action      VARCHAR(100)  NOT NULL,
    resource    VARCHAR(255),
    method      VARCHAR(10),
    status_code SMALLINT,
    ip_address  VARCHAR(45),
    user_agent  VARCHAR(512),
    duration_ms BIGINT,
    request_id  VARCHAR(36),
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_user_id    ON audit_logs (user_id);
CREATE INDEX idx_audit_logs_created_at ON audit_logs (created_at DESC);
CREATE INDEX idx_audit_logs_action     ON audit_logs (action);
CREATE INDEX idx_audit_logs_status     ON audit_logs (status_code)
    WHERE status_code >= 400;
