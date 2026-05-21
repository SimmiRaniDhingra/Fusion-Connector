package com.foxit.fusion.adminportal.application.command.org;

public final class CreateOrgCommand {
    private final String tenantId;
    private final String externalOrgId;
    private final String name;

    private CreateOrgCommand(Builder builder) {
        this.tenantId = builder.tenantId;
        this.externalOrgId = builder.externalOrgId;
        this.name = builder.name;
    }

    public String getTenantId() { return tenantId; }
    public String getExternalOrgId() { return externalOrgId; }
    public String getName() { return name; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String tenantId;
        private String externalOrgId;
        private String name;

        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public Builder externalOrgId(String externalOrgId) { this.externalOrgId = externalOrgId; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public CreateOrgCommand build() { return new CreateOrgCommand(this); }
    }
}
