package com.foxit.fusion.adminportal.application.exceptionhandler;

public class ConnectorNotFoundException extends RuntimeException {
    public ConnectorNotFoundException(String crmSlug) {
        super("Connector not found in catalog: " + crmSlug);
    }
}
