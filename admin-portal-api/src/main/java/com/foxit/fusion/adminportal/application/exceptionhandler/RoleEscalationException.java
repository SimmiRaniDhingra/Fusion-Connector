package com.foxit.fusion.adminportal.application.exceptionhandler;

public class RoleEscalationException extends RuntimeException {
    public RoleEscalationException() {
        super("Cannot assign TENANT_OWNER via role map");
    }
}
