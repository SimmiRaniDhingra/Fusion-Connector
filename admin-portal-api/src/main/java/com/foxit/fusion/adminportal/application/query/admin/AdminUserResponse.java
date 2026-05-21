package com.foxit.fusion.adminportal.application.query.admin;

import com.foxit.fusion.adminportal.domain.model.AdminState;
import com.foxit.fusion.adminportal.domain.model.ImsRole;

public record AdminUserResponse(
        String adminUserId,
        String email,
        AdminState state,
        ImsRole role
) {}
