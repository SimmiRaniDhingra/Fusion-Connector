package com.foxit.fusion.adminportal.domain.model;

import java.util.Map;

public record RoleMap(
        String tenantId,
        Map<String, ImsRole> mappings,
        ImsRole defaultRole,
        boolean allowOrgAdminSelfAssign
) {}
