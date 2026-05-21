package com.foxit.fusion.adminportal.application.query.admin;

public final class ListOrgAdminsQuery {
    private final String orgId;

    private ListOrgAdminsQuery(Builder builder) {
        this.orgId = builder.orgId;
    }

    public String getOrgId() { return orgId; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String orgId;

        public Builder orgId(String orgId) { this.orgId = orgId; return this; }
        public ListOrgAdminsQuery build() { return new ListOrgAdminsQuery(this); }
    }
}
