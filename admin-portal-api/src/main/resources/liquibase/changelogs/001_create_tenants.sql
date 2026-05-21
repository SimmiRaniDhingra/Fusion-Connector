--liquibase formatted sql
--changeset fusion:001
CREATE TABLE tenants (
    id                      VARCHAR(64) PRIMARY KEY,
    name                    VARCHAR(255) NOT NULL,
    contact_email           VARCHAR(255) NOT NULL,
    webhook_url             VARCHAR(500),
    webhook_secret_hash     TEXT,
    allowed_origins         TEXT NOT NULL DEFAULT '[]',
    allowed_crm_slugs       TEXT NOT NULL DEFAULT '[]',
    status                  VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    default_connection_mode VARCHAR(50),
    owner_user_id           VARCHAR(128),
    created_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_tenants_status ON tenants(status);
