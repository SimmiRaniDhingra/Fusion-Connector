package com.foxit.fusion.adminportal.application.command.token;

import com.foxit.fusion.adminportal.domain.model.ImsRole;

import java.time.Instant;

public record UserSessionTokenResponse(
        String orgId,
        String externalUserId,
        ImsRole resolvedRole,
        String sessionToken,
        Instant expiresAt
) {}
