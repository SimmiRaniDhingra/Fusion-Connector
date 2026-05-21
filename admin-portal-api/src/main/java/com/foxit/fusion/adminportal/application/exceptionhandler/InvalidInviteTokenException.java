package com.foxit.fusion.adminportal.application.exceptionhandler;

public class InvalidInviteTokenException extends RuntimeException {
    public InvalidInviteTokenException() {
        super("Invalid or expired invite token");
    }
}
