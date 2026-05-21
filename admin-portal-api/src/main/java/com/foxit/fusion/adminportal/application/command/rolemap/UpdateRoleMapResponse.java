package com.foxit.fusion.adminportal.application.command.rolemap;

import com.foxit.fusion.adminportal.domain.model.ImsRole;

import java.util.Map;

public record UpdateRoleMapResponse(
        String tenantId,
        Map<String, ImsRole> mappings,
        ImsRole defaultRole
) {}
