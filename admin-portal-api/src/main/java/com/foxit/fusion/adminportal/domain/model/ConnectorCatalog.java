package com.foxit.fusion.adminportal.domain.model;

import java.util.List;

public record ConnectorCatalog(
        String id,
        String crmSlug,
        String displayName,
        String tier,
        String authType,
        List<String> enabledObjects,
        String logoUrl,
        boolean isActive
) {}
