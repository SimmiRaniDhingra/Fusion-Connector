package com.foxit.fusion.adminportal.application.command.admin;

public final class AcceptAdminInviteCommand {
    private final String adminUserId;
    private final String inviteToken;

    private AcceptAdminInviteCommand(Builder builder) {
        this.adminUserId = builder.adminUserId;
        this.inviteToken = builder.inviteToken;
    }

    public String getAdminUserId() { return adminUserId; }
    public String getInviteToken() { return inviteToken; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String adminUserId;
        private String inviteToken;

        public Builder adminUserId(String adminUserId) { this.adminUserId = adminUserId; return this; }
        public Builder inviteToken(String inviteToken) { this.inviteToken = inviteToken; return this; }
        public AcceptAdminInviteCommand build() { return new AcceptAdminInviteCommand(this); }
    }
}
