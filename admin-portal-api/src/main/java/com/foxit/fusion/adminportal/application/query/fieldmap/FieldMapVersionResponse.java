package com.foxit.fusion.adminportal.application.query.fieldmap;

import java.util.List;
import java.util.Map;

public record FieldMapVersionResponse(
        String id,
        String fieldMapId,
        int version,
        List<Map<String, Object>> entries,
        String createdBy,
        String changeNote,
        boolean isActive,
        String createdAt
) {}
