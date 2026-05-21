package com.foxit.fusion.adminportal.application.command.token;

public final class IssueOrgTokenCommand {
    private final String orgId;
    private final String tenantId;

    private IssueOrgTokenCommand(Builder builder) {
        this.orgId = builder.orgId;
        this.tenantId = builder.tenantId;
    }

    public String getOrgId() { return orgId; }
    public String getTenantId() { return tenantId; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String orgId;
        private String tenantId;

        public Builder orgId(String orgId) { this.orgId = orgId; return this; }
        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public IssueOrgTokenCommand build() { return new IssueOrgTokenCommand(this); }
    }
}
