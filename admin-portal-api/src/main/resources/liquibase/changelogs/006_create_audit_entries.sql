--liquibase formatted sql
--changeset fusion:006
CREATE TABLE audit_entries (
    id             VARCHAR(64) PRIMARY KEY,
    tenant_id      VARCHAR(64) NOT NULL,
    actor_user_id  VARCHAR(255) NOT NULL,
    action         VARCHAR(100) NOT NULL,
    target_user_id VARCHAR(255),
    org_id         VARCHAR(64),
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_entries_tenant_id ON audit_entries(tenant_id);
CREATE INDEX idx_audit_entries_created_at ON audit_entries(created_at DESC);
