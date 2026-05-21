package com.foxit.fusion.adminportal.application.query.rolemap;

public final class GetRoleMapQuery {
    private final String tenantId;

    private GetRoleMapQuery(Builder builder) {
        this.tenantId = builder.tenantId;
    }

    public String getTenantId() { return tenantId; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String tenantId;

        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public GetRoleMapQuery build() { return new GetRoleMapQuery(this); }
    }
}
