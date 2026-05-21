--liquibase formatted sql
--changeset fusion:004
CREATE TYPE assignment_state AS ENUM ('PENDING', 'ACTIVE', 'SUSPENDED', 'REVOKED');
CREATE TYPE ims_role AS ENUM ('TENANT_OWNER', 'TENANT_ADMIN', 'ORG_ADMIN', 'ORG_USER');

-- Unified admin users table: org_id NULL = tenant-level admin, org_id SET = org-level admin
-- The 'role' column (ims_role enum) distinguishes TENANT_OWNER / TENANT_ADMIN / ORG_ADMIN
CREATE TABLE admin_users (
    id               VARCHAR(64) PRIMARY KEY,
    tenant_id        VARCHAR(64) NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    org_id           VARCHAR(64) REFERENCES orgs(id) ON DELETE CASCADE,
    email            VARCHAR(255) NOT NULL,
    external_user_id VARCHAR(255),
    state            VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    role             VARCHAR(50) NOT NULL,
    invited_by       VARCHAR(255),
    invited_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    accepted_at      TIMESTAMP WITH TIME ZONE,
    revoked_at       TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_admin_users_tenant_id ON admin_users(tenant_id);
CREATE INDEX idx_admin_users_org_id ON admin_users(org_id);
CREATE INDEX idx_admin_users_email ON admin_users(email);
CREATE INDEX idx_admin_users_state ON admin_users(state);
