--liquibase formatted sql
--changeset fusion:009

CREATE TABLE field_maps (
    id               VARCHAR(64) PRIMARY KEY,
    tenant_id        VARCHAR(64) NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    org_id           VARCHAR(64) NOT NULL REFERENCES orgs(id) ON DELETE CASCADE,
    connector_id     VARCHAR(64) NOT NULL REFERENCES org_connectors(id) ON DELETE CASCADE,
    current_version  INTEGER     NOT NULL DEFAULT 1,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_field_map UNIQUE (org_id, connector_id)
);

CREATE INDEX idx_field_maps_org_id      ON field_maps(org_id);
CREATE INDEX idx_field_maps_tenant_id   ON field_maps(tenant_id);
CREATE INDEX idx_field_maps_connector_id ON field_maps(connector_id);
