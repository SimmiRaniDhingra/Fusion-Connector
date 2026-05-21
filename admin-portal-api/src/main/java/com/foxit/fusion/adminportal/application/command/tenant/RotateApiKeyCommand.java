package com.foxit.fusion.adminportal.application.command.tenant;

public final class RotateApiKeyCommand {
    private final String tenantId;

    private RotateApiKeyCommand(Builder builder) {
        this.tenantId = builder.tenantId;
    }

    public String getTenantId() { return tenantId; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String tenantId;

        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public RotateApiKeyCommand build() { return new RotateApiKeyCommand(this); }
    }
}
