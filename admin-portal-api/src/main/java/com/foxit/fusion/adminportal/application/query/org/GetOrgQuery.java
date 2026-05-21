package com.foxit.fusion.adminportal.application.query.org;

public final class GetOrgQuery {
    private final String orgId;

    private GetOrgQuery(Builder builder) {
        this.orgId = builder.orgId;
    }

    public String getOrgId() { return orgId; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String orgId;

        public Builder orgId(String orgId) { this.orgId = orgId; return this; }
        public GetOrgQuery build() { return new GetOrgQuery(this); }
    }
}
