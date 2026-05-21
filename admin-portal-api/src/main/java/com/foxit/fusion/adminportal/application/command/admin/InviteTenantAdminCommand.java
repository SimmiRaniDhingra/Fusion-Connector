package com.foxit.fusion.adminportal.application.command.admin;

public final class InviteTenantAdminCommand {
    private final String tenantId;
    private final String email;
    private final String invitedBy;

    private InviteTenantAdminCommand(Builder builder) {
        this.tenantId = builder.tenantId;
        this.email = builder.email;
        this.invitedBy = builder.invitedBy;
    }

    public String getTenantId() { return tenantId; }
    public String getEmail() { return email; }
    public String getInvitedBy() { return invitedBy; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String tenantId;
        private String email;
        private String invitedBy;

        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public Builder email(String email) { this.email = email; return this; }
        public Builder invitedBy(String invitedBy) { this.invitedBy = invitedBy; return this; }
        public InviteTenantAdminCommand build() { return new InviteTenantAdminCommand(this); }
    }
}
