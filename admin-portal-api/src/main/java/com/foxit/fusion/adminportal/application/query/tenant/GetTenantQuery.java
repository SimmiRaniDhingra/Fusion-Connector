package com.foxit.fusion.adminportal.application.query.tenant;

public final class GetTenantQuery {
    private final String tenantId;

    private GetTenantQuery(Builder builder) {
        this.tenantId = builder.tenantId;
    }

    public String getTenantId() { return tenantId; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String tenantId;

        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public GetTenantQuery build() { return new GetTenantQuery(this); }
    }
}
