package com.foxit.fusion.adminportal.application.query.rolemap;

import com.foxit.fusion.adminportal.domain.model.ImsRole;

import java.util.Map;

public record RoleMapResponse(
        String tenantId,
        Map<String, ImsRole> mappings,
        ImsRole defaultRole
) {}
