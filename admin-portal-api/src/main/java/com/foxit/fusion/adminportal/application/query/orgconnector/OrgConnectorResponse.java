package com.foxit.fusion.adminportal.application.query.orgconnector;

import java.util.List;

public record OrgConnectorResponse(
        String id,
        String orgId,
        String tenantId,
        String connectorId,
        String crmSlug,
        String displayName,
        String connectionMode,
        String status,
        List<String> enabledObjects,
        String lastSyncedAt,
        String errorMessage,
        String createdAt
) {}
