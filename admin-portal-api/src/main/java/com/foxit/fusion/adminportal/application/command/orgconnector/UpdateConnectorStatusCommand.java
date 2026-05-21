package com.foxit.fusion.adminportal.application.command.orgconnector;

public final class UpdateConnectorStatusCommand {

    private final String connectorId;
    private final String status;
    private final String errorMessage;

    private UpdateConnectorStatusCommand(Builder builder) {
        this.connectorId = builder.connectorId;
        this.status = builder.status;
        this.errorMessage = builder.errorMessage;
    }

    public String getConnectorId() { return connectorId; }
    public String getStatus() { return status; }
    public String getErrorMessage() { return errorMessage; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String connectorId;
        private String status;
        private String errorMessage;

        public Builder connectorId(String connectorId) { this.connectorId = connectorId; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder errorMessage(String errorMessage) { this.errorMessage = errorMessage; return this; }
        public UpdateConnectorStatusCommand build() { return new UpdateConnectorStatusCommand(this); }
    }
}
