package com.foxit.fusion.adminportal.application.command.tenant;

public final class CreateTenantCommand {
    private final String name;
    private final String contactEmail;

    private CreateTenantCommand(Builder builder) {
        this.name = builder.name;
        this.contactEmail = builder.contactEmail;
    }

    public String getName() { return name; }
    public String getContactEmail() { return contactEmail; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String name;
        private String contactEmail;

        public Builder name(String name) { this.name = name; return this; }
        public Builder contactEmail(String contactEmail) { this.contactEmail = contactEmail; return this; }
        public CreateTenantCommand build() { return new CreateTenantCommand(this); }
    }
}
