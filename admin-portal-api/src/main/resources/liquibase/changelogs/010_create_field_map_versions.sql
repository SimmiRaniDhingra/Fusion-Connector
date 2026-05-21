--liquibase formatted sql
--changeset fusion:010

CREATE TABLE field_map_versions (
    id            VARCHAR(64) PRIMARY KEY,
    field_map_id  VARCHAR(64) NOT NULL REFERENCES field_maps(id) ON DELETE CASCADE,
    tenant_id     VARCHAR(64) NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    version       INTEGER     NOT NULL,
    entries       JSONB       NOT NULL DEFAULT '[]',
    -- Each entry shape:
    -- {
    --   "fieldId":        "fld_001",
    --   "imsFieldKey":    "contact.first_name",
    --   "objectType":     "Contact",
    --   "mergeFieldPath": "first_name",
    --   "resolutionMode": "USER_LINKED_ACCOUNT",
    --   "required":       true,
    --   "fallbackValue":  ""
    -- }
    created_by    VARCHAR(255),                              -- actorUserId who saved this version
    change_note   TEXT,                                      -- optional description of what changed
    is_active     BOOLEAN     NOT NULL DEFAULT TRUE,         -- current live version
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_field_map_version UNIQUE (field_map_id, version)
);

CREATE INDEX idx_fmv_field_map_id ON field_map_versions(field_map_id);
CREATE INDEX idx_fmv_tenant_id    ON field_map_versions(tenant_id);
CREATE INDEX idx_fmv_is_active    ON field_map_versions(is_active);
