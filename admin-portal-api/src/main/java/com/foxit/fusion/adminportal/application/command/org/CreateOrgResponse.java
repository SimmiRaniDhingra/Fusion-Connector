package com.foxit.fusion.adminportal.application.command.org;

public record CreateOrgResponse(
        String orgId,
        String tenantId,
        String externalOrgId,
        String name
) {}
