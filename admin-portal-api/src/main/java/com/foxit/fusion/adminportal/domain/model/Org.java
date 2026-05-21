package com.foxit.fusion.adminportal.domain.model;

public record Org(
        String id,
        String tenantId,
        String externalOrgId,
        String name,
        String status,
        int connectorCount,
        String createdAt
) {}
