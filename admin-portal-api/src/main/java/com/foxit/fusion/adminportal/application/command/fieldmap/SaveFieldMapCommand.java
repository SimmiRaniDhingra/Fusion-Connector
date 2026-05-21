package com.foxit.fusion.adminportal.application.command.fieldmap;

import java.util.List;
import java.util.Map;

public final class SaveFieldMapCommand {

    private final String tenantId;
    private final String orgId;
    private final String connectorId;
    private final List<Map<String, Object>> entries;
    private final String createdBy;
    private final String changeNote;

    private SaveFieldMapCommand(Builder builder) {
        this.tenantId = builder.tenantId;
        this.orgId = builder.orgId;
        this.connectorId = builder.connectorId;
        this.entries = builder.entries;
        this.createdBy = builder.createdBy;
        this.changeNote = builder.changeNote;
    }

    public String getTenantId() { return tenantId; }
    public String getOrgId() { return orgId; }
    public String getConnectorId() { return connectorId; }
    public List<Map<String, Object>> getEntries() { return entries; }
    public String getCreatedBy() { return createdBy; }
    public String getChangeNote() { return changeNote; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String tenantId;
        private String orgId;
        private String connectorId;
        private List<Map<String, Object>> entries;
        private String createdBy;
        private String changeNote;

        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public Builder orgId(String orgId) { this.orgId = orgId; return this; }
        public Builder connectorId(String connectorId) { this.connectorId = connectorId; return this; }
        public Builder entries(List<Map<String, Object>> entries) { this.entries = entries; return this; }
        public Builder createdBy(String createdBy) { this.createdBy = createdBy; return this; }
        public Builder changeNote(String changeNote) { this.changeNote = changeNote; return this; }
        public SaveFieldMapCommand build() { return new SaveFieldMapCommand(this); }
    }
}
