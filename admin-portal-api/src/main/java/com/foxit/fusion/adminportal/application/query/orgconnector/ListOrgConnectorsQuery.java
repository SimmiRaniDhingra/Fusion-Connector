package com.foxit.fusion.adminportal.application.query.orgconnector;

public final class ListOrgConnectorsQuery {

    private final String orgId;

    private ListOrgConnectorsQuery(Builder builder) {
        this.orgId = builder.orgId;
    }

    public String getOrgId() { return orgId; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String orgId;
        public Builder orgId(String orgId) { this.orgId = orgId; return this; }
        public ListOrgConnectorsQuery build() { return new ListOrgConnectorsQuery(this); }
    }
}
