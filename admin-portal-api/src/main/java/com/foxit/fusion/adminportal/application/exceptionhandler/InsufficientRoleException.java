package com.foxit.fusion.adminportal.application.exceptionhandler;

import com.foxit.fusion.adminportal.domain.model.ImsRole;

public class InsufficientRoleException extends RuntimeException {
    public InsufficientRoleException(ImsRole required, ImsRole actual) {
        super("Insufficient role: required " + required + " but was " + actual);
    }
}
