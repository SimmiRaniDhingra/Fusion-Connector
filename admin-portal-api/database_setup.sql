-- ============================================================
--  FusionConnectors Admin Portal — Full Database Setup Script
--  Run this in DBeaver against your PostgreSQL instance
--  Database: fusion_connectors
-- ============================================================

-- ─────────────────────────────────────────────
-- STEP 0: Create the database (run once)
-- ─────────────────────────────────────────────
-- Run this separately while connected to the default "postgres" DB:
--   CREATE DATABASE fusion_connectors;
-- Then connect to fusion_connectors and run everything below.


-- ─────────────────────────────────────────────
-- Drop existing tables (for clean re-run)
-- ─────────────────────────────────────────────
DROP TABLE IF EXISTS audit_entries   CASCADE;
DROP TABLE IF EXISTS role_maps       CASCADE;
DROP TABLE IF EXISTS admin_users     CASCADE;
DROP TABLE IF EXISTS api_keys        CASCADE;
DROP TABLE IF EXISTS orgs            CASCADE;
DROP TABLE IF EXISTS tenants         CASCADE;


-- ─────────────────────────────────────────────
-- 001  tenants
-- ─────────────────────────────────────────────
CREATE TABLE tenants (
    id                      VARCHAR(64)  PRIMARY KEY,
    name                    VARCHAR(255) NOT NULL,
    contact_email           VARCHAR(255) NOT NULL,
    webhook_url             VARCHAR(500),
    webhook_secret_hash     TEXT,
    allowed_origins         TEXT         NOT NULL DEFAULT '[]',
    allowed_crm_slugs       TEXT         NOT NULL DEFAULT '[]',
    status                  VARCHAR(50)  NOT NULL DEFAULT 'ACTIVE',
    default_connection_mode VARCHAR(50),
    owner_user_id           VARCHAR(128),
    created_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_tenants_status ON tenants(status);


-- ─────────────────────────────────────────────
-- 002  api_keys
-- ─────────────────────────────────────────────
CREATE TABLE api_keys (
    id           VARCHAR(64)  PRIMARY KEY,
    tenant_id    VARCHAR(64)  NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    hash         VARCHAR(500) NOT NULL,
    prefix       VARCHAR(20)  NOT NULL,
    last_used_at TIMESTAMP WITH TIME ZONE,
    rotated_at   TIMESTAMP WITH TIME ZONE,
    revoked_at   TIMESTAMP WITH TIME ZONE,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_api_keys_tenant_id ON api_keys(tenant_id);
CREATE INDEX idx_api_keys_prefix    ON api_keys(prefix);


-- ─────────────────────────────────────────────
-- 003  orgs
-- ─────────────────────────────────────────────
CREATE TABLE orgs (
    id                           VARCHAR(64)  PRIMARY KEY,
    tenant_id                    VARCHAR(64)  NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    external_org_id              VARCHAR(255) NOT NULL,
    name                         VARCHAR(255) NOT NULL,
    status                       VARCHAR(50)  NOT NULL DEFAULT 'ACTIVE',
    connector_count              INTEGER      NOT NULL DEFAULT 0,
    active_user_connection_count INTEGER      NOT NULL DEFAULT 0,
    created_at                   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at                   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_org_external UNIQUE (tenant_id, external_org_id)
);

CREATE INDEX idx_orgs_tenant_id ON orgs(tenant_id);


-- ─────────────────────────────────────────────
-- 004  admin_users
--      org_id NULL  = tenant-level admin
--      org_id SET   = org-level admin
--      role values  : TENANT_OWNER | TENANT_ADMIN | ORG_ADMIN | ORG_USER
--      state values : PENDING | ACTIVE | SUSPENDED | REVOKED
-- ─────────────────────────────────────────────
CREATE TABLE admin_users (
    id               VARCHAR(64)  PRIMARY KEY,
    tenant_id        VARCHAR(64)  NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    org_id           VARCHAR(64)  REFERENCES orgs(id) ON DELETE CASCADE,
    email            VARCHAR(255) NOT NULL,
    external_user_id VARCHAR(255),
    state            VARCHAR(50)  NOT NULL DEFAULT 'PENDING',
    role             VARCHAR(50)  NOT NULL,
    invited_by       VARCHAR(255),
    invited_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    accepted_at      TIMESTAMP WITH TIME ZONE,
    revoked_at       TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_admin_users_tenant_id ON admin_users(tenant_id);
CREATE INDEX idx_admin_users_org_id    ON admin_users(org_id);
CREATE INDEX idx_admin_users_email     ON admin_users(email);
CREATE INDEX idx_admin_users_state     ON admin_users(state);


-- ─────────────────────────────────────────────
-- 005  role_maps  (one row per tenant)
-- ─────────────────────────────────────────────
CREATE TABLE role_maps (
    tenant_id                   VARCHAR(64) PRIMARY KEY REFERENCES tenants(id) ON DELETE CASCADE,
    mappings_json               TEXT        NOT NULL DEFAULT '[]',
    default_role                VARCHAR(50) NOT NULL DEFAULT 'ORG_USER',
    allow_org_admin_self_assign BOOLEAN     NOT NULL DEFAULT FALSE,
    updated_at                  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);


-- ─────────────────────────────────────────────
-- 006  audit_entries
-- ─────────────────────────────────────────────
CREATE TABLE audit_entries (
    id             VARCHAR(64)  PRIMARY KEY,
    tenant_id      VARCHAR(64)  NOT NULL,
    actor_user_id  VARCHAR(255) NOT NULL,
    action         VARCHAR(100) NOT NULL,
    target_user_id VARCHAR(255),
    org_id         VARCHAR(64),
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_entries_tenant_id  ON audit_entries(tenant_id);
CREATE INDEX idx_audit_entries_created_at ON audit_entries(created_at DESC);


-- ─────────────────────────────────────────────
-- Verify: list all created tables
-- ─────────────────────────────────────────────
SELECT table_name
FROM   information_schema.tables
WHERE  table_schema = 'public'
ORDER  BY table_name;
