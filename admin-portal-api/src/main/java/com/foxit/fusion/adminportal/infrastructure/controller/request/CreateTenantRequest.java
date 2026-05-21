package com.foxit.fusion.adminportal.infrastructure.controller.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTenantRequest(
        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        @NotBlank(message = "contactEmail is required")
        @Email(message = "contactEmail must be a valid email address")
        String contactEmail
) {}
