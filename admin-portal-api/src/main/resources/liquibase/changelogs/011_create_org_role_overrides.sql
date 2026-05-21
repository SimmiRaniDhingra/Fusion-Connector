--liquibase formatted sql
--changeset fusion:011
CREATE TABLE org_role_overrides (
    id            VARCHAR(36)  PRIMARY KEY,
    tenant_id     VARCHAR(64)  NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    org_id        VARCHAR(64)  NOT NULL REFERENCES orgs(id) ON DELETE CASCADE,
    mappings_json TEXT         NOT NULL DEFAULT '{}',
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, org_id)
);

CREATE INDEX idx_org_role_overrides_tenant ON org_role_overrides(tenant_id);
