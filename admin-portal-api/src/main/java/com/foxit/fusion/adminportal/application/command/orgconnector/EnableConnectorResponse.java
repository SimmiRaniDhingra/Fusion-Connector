package com.foxit.fusion.adminportal.application.command.orgconnector;

import java.util.List;

public record EnableConnectorResponse(
        String id,
        String orgId,
        String crmSlug,
        String displayName,
        String connectionMode,
        String status,
        List<String> enabledObjects,
        String createdAt
) {}
