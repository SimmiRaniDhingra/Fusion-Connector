package com.foxit.fusion.adminportal.application.exceptionhandler;

public class TenantNotFoundException extends RuntimeException {
    public TenantNotFoundException(String id) {
        super("Tenant not found: " + id);
    }
}
