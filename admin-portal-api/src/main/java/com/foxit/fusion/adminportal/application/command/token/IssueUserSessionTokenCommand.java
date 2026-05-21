package com.foxit.fusion.adminportal.application.command.token;

public final class IssueUserSessionTokenCommand {
    private final String orgId;
    private final String externalUserId;
    private final String externalRole;
    private final String tenantId;

    private IssueUserSessionTokenCommand(Builder builder) {
        this.orgId = builder.orgId;
        this.externalUserId = builder.externalUserId;
        this.externalRole = builder.externalRole;
        this.tenantId = builder.tenantId;
    }

    public String getOrgId() { return orgId; }
    public String getExternalUserId() { return externalUserId; }
    public String getExternalRole() { return externalRole; }
    public String getTenantId() { return tenantId; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String orgId;
        private String externalUserId;
        private String externalRole;
        private String tenantId;

        public Builder orgId(String orgId) { this.orgId = orgId; return this; }
        public Builder externalUserId(String externalUserId) { this.externalUserId = externalUserId; return this; }
        public Builder externalRole(String externalRole) { this.externalRole = externalRole; return this; }
        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public IssueUserSessionTokenCommand build() { return new IssueUserSessionTokenCommand(this); }
    }
}
