package com.foxit.fusion.adminportal.application.command.fieldmap;

import java.util.List;
import java.util.Map;

public record SaveFieldMapResponse(
        String fieldMapId,
        String versionId,
        int version,
        List<Map<String, Object>> entries,
        String createdAt
) {}
