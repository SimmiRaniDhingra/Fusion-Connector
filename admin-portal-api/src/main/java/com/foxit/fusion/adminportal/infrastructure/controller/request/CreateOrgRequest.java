package com.foxit.fusion.adminportal.infrastructure.controller.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateOrgRequest(
        @NotBlank(message = "externalOrgId is required")
        @Size(max = 255)
        String externalOrgId,

        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name
) {}
