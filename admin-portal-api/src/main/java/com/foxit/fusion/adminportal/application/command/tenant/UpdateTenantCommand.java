package com.foxit.fusion.adminportal.application.command.tenant;

public final class UpdateTenantCommand {
    private final String tenantId;
    private final String contactEmail;
    private final String webhookUrl;

    private UpdateTenantCommand(Builder builder) {
        this.tenantId = builder.tenantId;
        this.contactEmail = builder.contactEmail;
        this.webhookUrl = builder.webhookUrl;
    }

    public String getTenantId() { return tenantId; }
    public String getContactEmail() { return contactEmail; }
    public String getWebhookUrl() { return webhookUrl; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String tenantId;
        private String contactEmail;
        private String webhookUrl;

        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public Builder contactEmail(String contactEmail) { this.contactEmail = contactEmail; return this; }
        public Builder webhookUrl(String webhookUrl) { this.webhookUrl = webhookUrl; return this; }
        public UpdateTenantCommand build() { return new UpdateTenantCommand(this); }
    }
}
