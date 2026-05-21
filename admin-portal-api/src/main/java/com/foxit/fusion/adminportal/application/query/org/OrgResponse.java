package com.foxit.fusion.adminportal.application.query.org;

public record OrgResponse(
        String orgId,
        String tenantId,
        String externalOrgId,
        String name,
        String status,
        int connectorCount,
        String createdAt
) {}
