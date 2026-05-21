package com.foxit.fusion.adminportal.application.query.rolemap;

import com.foxit.fusion.adminportal.domain.model.ImsRole;

import java.util.List;
import java.util.Map;

public record OrgRoleOverrideResponse(
        String orgId,
        Map<String, ImsRole> mappings
) {
    public record ListResponse(List<OrgRoleOverrideResponse> overrides) {}
}
