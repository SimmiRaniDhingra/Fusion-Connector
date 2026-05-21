package com.foxit.fusion.adminportal.application.query.rolemap;

public final class TestRoleMapQuery {
    private final String tenantId;
    private final String externalRole;
    private final String orgId; // optional — if set, org override is checked first

    private TestRoleMapQuery(Builder builder) {
        this.tenantId = builder.tenantId;
        this.externalRole = builder.externalRole;
        this.orgId = builder.orgId;
    }

    public String getTenantId() { return tenantId; }
    public String getExternalRole() { return externalRole; }
    public String getOrgId() { return orgId; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String tenantId;
        private String externalRole;
        private String orgId;

        public Builder tenantId(String tenantId) { this.tenantId = tenantId; return this; }
        public Builder externalRole(String externalRole) { this.externalRole = externalRole; return this; }
        public Builder orgId(String orgId) { this.orgId = orgId; return this; }
        public TestRoleMapQuery build() { return new TestRoleMapQuery(this); }
    }
}
