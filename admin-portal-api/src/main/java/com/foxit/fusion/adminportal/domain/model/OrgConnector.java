package com.foxit.fusion.adminportal.domain.model;

import java.time.Instant;
import java.util.List;

public record OrgConnector(
        String id,
        String tenantId,
        String orgId,
        String connectorId,
        String crmSlug,
        String connectionMode,
        String status,
        List<String> enabledObjects,
        String accountToken,
        Instant lastSyncedAt,
        String errorMessage,
        Instant createdAt,
        Instant updatedAt
) {}
