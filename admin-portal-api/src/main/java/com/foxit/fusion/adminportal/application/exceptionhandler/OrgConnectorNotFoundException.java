package com.foxit.fusion.adminportal.application.exceptionhandler;

public class OrgConnectorNotFoundException extends RuntimeException {
    public OrgConnectorNotFoundException(String id) {
        super("Org connector not found: " + id);
    }
}
