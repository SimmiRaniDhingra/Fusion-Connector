package com.foxit.fusion.adminportal.application.exceptionhandler;

public class OrgNotFoundException extends RuntimeException {
    public OrgNotFoundException(String id) {
        super("Org not found: " + id);
    }
}
