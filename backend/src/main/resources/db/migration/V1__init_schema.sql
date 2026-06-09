-- Stratosphere baseline schema
-- Version 1: users, organizations, refresh_tokens, audit_log

CREATE TABLE organizations (
    id                 VARCHAR(36)   PRIMARY KEY,
    organization_name  VARCHAR(200)  NOT NULL,
    description        VARCHAR(1000),
    status             VARCHAR(30)   NOT NULL,
    created_at         TIMESTAMPTZ   NOT NULL,
    updated_at         TIMESTAMPTZ   NOT NULL,
    created_by         VARCHAR(100),
    updated_by         VARCHAR(100),
    version            BIGINT        NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX idx_orgs_name   ON organizations (LOWER(organization_name));
CREATE INDEX        idx_orgs_status ON organizations (status);

CREATE TABLE users (
    id              VARCHAR(36)   PRIMARY KEY,
    first_name      VARCHAR(100)  NOT NULL,
    last_name       VARCHAR(100)  NOT NULL,
    email           VARCHAR(320)  NOT NULL,
    phone_number    VARCHAR(30),
    password_hash   VARCHAR(100)  NOT NULL,
    role            VARCHAR(30)   NOT NULL,
    status          VARCHAR(30)   NOT NULL,
    organization_id VARCHAR(36)   REFERENCES organizations(id),
    last_login_at   TIMESTAMPTZ,
    created_at      TIMESTAMPTZ   NOT NULL,
    updated_at      TIMESTAMPTZ   NOT NULL,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    version         BIGINT        NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX idx_users_email          ON users (LOWER(email));
CREATE INDEX        idx_users_status         ON users (status);
CREATE INDEX        idx_users_organization_id ON users (organization_id);
CREATE INDEX        idx_users_role           ON users (role);

CREATE TABLE refresh_tokens (
    id          VARCHAR(36) PRIMARY KEY,
    user_id     VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(100) NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked     BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL
);
CREATE UNIQUE INDEX idx_refresh_tokens_hash ON refresh_tokens (token_hash);
CREATE INDEX        idx_refresh_tokens_user ON refresh_tokens (user_id);

CREATE TABLE audit_log (
    id            BIGSERIAL   PRIMARY KEY,
    user_id       VARCHAR(36),
    user_email    VARCHAR(320),
    action        VARCHAR(100) NOT NULL,
    resource_type VARCHAR(100),
    resource_id   VARCHAR(36),
    details       VARCHAR(2000),
    ip_address    VARCHAR(50),
    user_agent    VARCHAR(500),
    occurred_at   TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_audit_user_time ON audit_log (user_id, occurred_at DESC);
CREATE INDEX idx_audit_action    ON audit_log (action);
