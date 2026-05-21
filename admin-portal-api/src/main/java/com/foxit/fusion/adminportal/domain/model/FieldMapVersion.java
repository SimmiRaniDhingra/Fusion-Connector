package com.foxit.fusion.adminportal.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record FieldMapVersion(
        String id,
        String fieldMapId,
        String tenantId,
        int version,
        List<Map<String, Object>> entries,
        String createdBy,
        String changeNote,
        boolean isActive,
        Instant createdAt
) {}
