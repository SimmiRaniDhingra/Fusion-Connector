package com.foxit.fusion.adminportal.application.exceptionhandler;

public class AdminNotFoundException extends RuntimeException {
    public AdminNotFoundException(String id) {
        super("Admin not found: " + id);
    }
}
