package com.foxit.fusion.adminportal.application.command.admin;

public final class SuspendAdminCommand {
    private final String adminUserId;
    private final String actorUserId;

    private SuspendAdminCommand(Builder builder) {
        this.adminUserId = builder.adminUserId;
        this.actorUserId = builder.actorUserId;
    }

    public String getAdminUserId() { return adminUserId; }
    public String getActorUserId() { return actorUserId; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String adminUserId;
        private String actorUserId;

        public Builder adminUserId(String adminUserId) { this.adminUserId = adminUserId; return this; }
        public Builder actorUserId(String actorUserId) { this.actorUserId = actorUserId; return this; }
        public SuspendAdminCommand build() { return new SuspendAdminCommand(this); }
    }
}
