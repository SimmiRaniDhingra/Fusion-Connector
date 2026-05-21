package com.foxit.fusion.adminportal.infrastructure.controller.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record InviteAdminRequest(
        @NotBlank(message = "email is required")
        @Email(message = "email must be valid")
        String email,

        String orgId
) {}
