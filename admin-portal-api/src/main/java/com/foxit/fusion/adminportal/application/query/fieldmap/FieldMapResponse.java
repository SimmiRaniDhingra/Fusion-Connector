package com.foxit.fusion.adminportal.application.query.fieldmap;

import java.util.List;
import java.util.Map;

public record FieldMapResponse(
        String fieldMapId,
        String orgId,
        String connectorId,
        int currentVersion,
        List<Map<String, Object>> entries,
        String updatedAt
) {}
