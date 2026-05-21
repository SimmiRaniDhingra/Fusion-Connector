package com.foxit.fusion.adminportal.application.query.tenant;

public record TenantResponse(
        String tenantId,
        String name,
        String contactEmail,
        String status,
        String webhookUrl,
        String createdAt,
        String updatedAt
) {}
