package com.foxit.fusion.adminportal.infrastructure.controller.request;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

public record SaveFieldMapRequest(
        @NotNull(message = "entries is required")
        List<Map<String, Object>> entries,

        String changeNote,

        String createdBy
) {}
