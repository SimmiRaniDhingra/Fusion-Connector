package com.foxit.fusion.adminportal.application.query.audit;

public final class ListAuditEntriesQuery {
    private final String tenantId;
    private final String orgId;

    private ListAuditEntriesQuery(Builder builder) {
        this.tenantId = builder.tenantId;
        this.orgId = builder.orgId;
    }

    public String getTenantId() { return tenantId; }
    public String getOrgId() { return orgId; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String tenantId;
        private String orgId;

        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public Builder orgId(String orgId) { this.orgId = orgId; return this; }
        public ListAuditEntriesQuery build() { return new ListAuditEntriesQuery(this); }
    }
}
