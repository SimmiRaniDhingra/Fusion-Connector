--liquibase formatted sql
--changeset fusion:005
CREATE TABLE role_maps (
    tenant_id                    VARCHAR(64) PRIMARY KEY REFERENCES tenants(id) ON DELETE CASCADE,
    mappings_json                TEXT NOT NULL DEFAULT '[]',
    default_role                 VARCHAR(50) NOT NULL DEFAULT 'ORG_USER',
    allow_org_admin_self_assign  BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at                   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
