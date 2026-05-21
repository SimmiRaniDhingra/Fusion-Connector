package com.foxit.fusion.adminportal.application.exceptionhandler;

public class DuplicateConnectorException extends RuntimeException {
    public DuplicateConnectorException(String crmSlug) {
        super("Connector already enabled for this org: " + crmSlug);
    }
}
