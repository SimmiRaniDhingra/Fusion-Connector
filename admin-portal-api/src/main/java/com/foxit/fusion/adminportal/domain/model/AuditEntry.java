package com.foxit.fusion.adminportal.domain.model;

import java.time.Instant;

public record AuditEntry(
        String id,
        String tenantId,
        String actorUserId,
        String action,
        String targetUserId,
        String orgId,
        Instant createdAt
) {}
