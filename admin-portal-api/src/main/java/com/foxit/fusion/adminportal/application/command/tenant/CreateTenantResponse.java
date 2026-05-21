package com.foxit.fusion.adminportal.application.command.tenant;

import java.time.Instant;

public record CreateTenantResponse(
        String tenantId,
        String name,
        String contactEmail,
        String imsApiKey,
        Instant createdAt
) {}
