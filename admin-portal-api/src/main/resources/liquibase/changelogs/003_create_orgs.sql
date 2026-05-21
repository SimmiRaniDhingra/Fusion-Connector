--liquibase formatted sql
--changeset fusion:003
CREATE TABLE orgs (
    id                           VARCHAR(64) PRIMARY KEY,
    tenant_id                    VARCHAR(64) NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    external_org_id              VARCHAR(255) NOT NULL,
    name                         VARCHAR(255) NOT NULL,
    status                       VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    connector_count              INTEGER NOT NULL DEFAULT 0,
    active_user_connection_count INTEGER NOT NULL DEFAULT 0,
    created_at                   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at                   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_org_external UNIQUE (tenant_id, external_org_id)
);

CREATE INDEX idx_orgs_tenant_id ON orgs(tenant_id);
