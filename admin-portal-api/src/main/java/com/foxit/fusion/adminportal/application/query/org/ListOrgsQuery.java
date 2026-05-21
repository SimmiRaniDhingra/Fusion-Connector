package com.foxit.fusion.adminportal.application.query.org;

public final class ListOrgsQuery {
    private final String tenantId;

    private ListOrgsQuery(Builder builder) {
        this.tenantId = builder.tenantId;
    }

    public String getTenantId() { return tenantId; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String tenantId;

        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public ListOrgsQuery build() { return new ListOrgsQuery(this); }
    }
}
