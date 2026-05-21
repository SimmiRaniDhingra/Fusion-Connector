package com.foxit.fusion.adminportal.application.query.audit;

public record AuditEntryResponse(
        String id,
        String tenantId,
        String actorUserId,
        String action,
        String targetUserId,
        String orgId,
        String createdAt
) {}
