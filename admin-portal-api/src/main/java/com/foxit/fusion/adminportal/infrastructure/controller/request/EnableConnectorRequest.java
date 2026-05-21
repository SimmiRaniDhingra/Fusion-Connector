package com.foxit.fusion.adminportal.infrastructure.controller.request;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record EnableConnectorRequest(
        @NotBlank(message = "crmSlug is required")
        String crmSlug,

        String connectionMode,

        List<String> enabledObjects
) {}
