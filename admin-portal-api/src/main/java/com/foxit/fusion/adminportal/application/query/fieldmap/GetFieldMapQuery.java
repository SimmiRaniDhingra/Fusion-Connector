package com.foxit.fusion.adminportal.application.query.fieldmap;

public final class GetFieldMapQuery {

    private final String orgId;
    private final String connectorId;

    private GetFieldMapQuery(Builder builder) {
        this.orgId = builder.orgId;
        this.connectorId = builder.connectorId;
    }

    public String getOrgId() { return orgId; }
    public String getConnectorId() { return connectorId; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String orgId;
        private String connectorId;

        public Builder orgId(String orgId) { this.orgId = orgId; return this; }
        public Builder connectorId(String connectorId) { this.connectorId = connectorId; return this; }
        public GetFieldMapQuery build() { return new GetFieldMapQuery(this); }
    }
}
