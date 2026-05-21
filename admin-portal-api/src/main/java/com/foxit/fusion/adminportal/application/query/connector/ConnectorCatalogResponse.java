package com.foxit.fusion.adminportal.application.query.connector;

import java.util.List;

public record ConnectorCatalogResponse(
        String id,
        String crmSlug,
        String displayName,
        String tier,
        String authType,
        List<String> enabledObjects,
        String logoUrl,
        boolean isActive
) {}
