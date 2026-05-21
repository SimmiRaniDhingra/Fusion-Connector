package com.foxit.fusion.adminportal.domain.model;

import java.util.Map;

public record OrgRoleOverride(
        String id,
        String tenantId,
        String orgId,
        Map<String, ImsRole> mappings
) {}
