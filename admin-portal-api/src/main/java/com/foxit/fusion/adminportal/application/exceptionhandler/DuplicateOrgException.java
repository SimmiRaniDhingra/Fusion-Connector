package com.foxit.fusion.adminportal.application.exceptionhandler;

public class DuplicateOrgException extends RuntimeException {
    public DuplicateOrgException(String externalOrgId) {
        super("Org already exists with externalOrgId: " + externalOrgId);
    }
}
