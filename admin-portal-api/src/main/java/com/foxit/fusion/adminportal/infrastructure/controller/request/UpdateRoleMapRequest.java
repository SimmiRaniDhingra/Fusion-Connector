package com.foxit.fusion.adminportal.infrastructure.controller.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record UpdateRoleMapRequest(
        @NotNull
        List<RoleMappingEntry> mappings,

        String defaultRole,

        Boolean allowOrgAdminSelfAssign
) {
    public record RoleMappingEntry(
            @NotBlank String externalRole,
            @NotBlank String imsRole
    ) {}
}
