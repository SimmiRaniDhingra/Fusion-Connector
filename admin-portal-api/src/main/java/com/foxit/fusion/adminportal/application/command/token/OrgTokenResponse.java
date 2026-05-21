package com.foxit.fusion.adminportal.application.command.token;

import java.time.Instant;

public record OrgTokenResponse(String orgId, String token, Instant expiresAt) {}
