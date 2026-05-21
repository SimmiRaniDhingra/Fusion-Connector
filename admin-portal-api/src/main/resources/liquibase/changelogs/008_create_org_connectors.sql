--liquibase formatted sql
--changeset fusion:008

CREATE TABLE org_connectors (
    id                  VARCHAR(64)  PRIMARY KEY,
    tenant_id           VARCHAR(64)  NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    org_id              VARCHAR(64)  NOT NULL REFERENCES orgs(id) ON DELETE CASCADE,
    connector_id        VARCHAR(64)  NOT NULL REFERENCES connector_catalog(id) ON DELETE RESTRICT,
    crm_slug            VARCHAR(100) NOT NULL,
    connection_mode     VARCHAR(50)  NOT NULL DEFAULT 'ORG_LEVEL',  -- ORG_LEVEL | USER_LEVEL
    status              VARCHAR(50)  NOT NULL DEFAULT 'PENDING_AUTH', -- PENDING_AUTH | ACTIVE | DISCONNECTED | ERROR
    enabled_objects     JSONB        NOT NULL DEFAULT '[]',          -- subset of connector_catalog.enabled_objects
    merge_link_token    TEXT,                                        -- short-lived, cleared after exchange
    account_token       TEXT,                                        -- encrypted Merge account token (ORG_LEVEL)
    last_synced_at      TIMESTAMP WITH TIME ZONE,
    error_message       TEXT,
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_org_connector UNIQUE (org_id, crm_slug)
);

CREATE INDEX idx_org_connectors_org_id    ON org_connectors(org_id);
CREATE INDEX idx_org_connectors_tenant_id ON org_connectors(tenant_id);
CREATE INDEX idx_org_connectors_status    ON org_connectors(status);
