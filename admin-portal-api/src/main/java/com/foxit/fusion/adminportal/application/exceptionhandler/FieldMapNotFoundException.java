package com.foxit.fusion.adminportal.application.exceptionhandler;

public class FieldMapNotFoundException extends RuntimeException {
    public FieldMapNotFoundException(String orgId, String connectorId) {
        super("Field map not found for org: " + orgId + " connector: " + connectorId);
    }
}
