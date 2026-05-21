package com.foxit.fusion.adminportal.application.query.admin;

public final class ListTenantAdminsQuery {
    private final String tenantId;

    private ListTenantAdminsQuery(Builder builder) {
        this.tenantId = builder.tenantId;
    }

    public String getTenantId() { return tenantId; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String tenantId;

        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public ListTenantAdminsQuery build() { return new ListTenantAdminsQuery(this); }
    }
}
