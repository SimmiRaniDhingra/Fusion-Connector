package com.foxit.fusion.adminportal.infrastructure.controller.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateTenantRequest(
        @Email String contactEmail,

        @Pattern(regexp = "https?://.+", message = "webhookUrl must be a valid HTTP/HTTPS URL")
        @Size(max = 500)
        String webhookUrl,

        String webhookSecret,

        String defaultConnectionMode
) {}
