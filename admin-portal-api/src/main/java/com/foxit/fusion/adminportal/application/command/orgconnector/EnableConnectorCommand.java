package com.foxit.fusion.adminportal.application.command.orgconnector;

import java.util.List;

public final class EnableConnectorCommand {

    private final String tenantId;
    private final String orgId;
    private final String crmSlug;
    private final String connectionMode;
    private final List<String> enabledObjects;

    private EnableConnectorCommand(Builder builder) {
        this.tenantId = builder.tenantId;
        this.orgId = builder.orgId;
        this.crmSlug = builder.crmSlug;
        this.connectionMode = builder.connectionMode;
        this.enabledObjects = builder.enabledObjects;
    }

    public String getTenantId() { return tenantId; }
    public String getOrgId() { return orgId; }
    public String getCrmSlug() { return crmSlug; }
    public String getConnectionMode() { return connectionMode; }
    public List<String> getEnabledObjects() { return enabledObjects; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String tenantId;
        private String orgId;
        private String crmSlug;
        private String connectionMode;
        private List<String> enabledObjects;

        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public Builder orgId(String orgId) { this.orgId = orgId; return this; }
        public Builder crmSlug(String crmSlug) { this.crmSlug = crmSlug; return this; }
        public Builder connectionMode(String connectionMode) { this.connectionMode = connectionMode; return this; }
        public Builder enabledObjects(List<String> enabledObjects) { this.enabledObjects = enabledObjects; return this; }
        public EnableConnectorCommand build() { return new EnableConnectorCommand(this); }
    }
}
