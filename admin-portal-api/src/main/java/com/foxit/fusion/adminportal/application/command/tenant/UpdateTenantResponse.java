package com.foxit.fusion.adminportal.application.command.tenant;

public record UpdateTenantResponse(
        String tenantId,
        String name,
        String contactEmail,
        String webhookUrl
) {}
