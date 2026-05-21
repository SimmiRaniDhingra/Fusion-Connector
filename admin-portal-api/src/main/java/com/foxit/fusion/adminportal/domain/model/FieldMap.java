package com.foxit.fusion.adminportal.domain.model;

import java.time.Instant;

public record FieldMap(
        String id,
        String tenantId,
        String orgId,
        String connectorId,
        int currentVersion,
        Instant createdAt,
        Instant updatedAt
) {}
