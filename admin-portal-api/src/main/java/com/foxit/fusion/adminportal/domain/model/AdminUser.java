package com.foxit.fusion.adminportal.domain.model;

public record AdminUser(
        String id,
        String tenantId,
        String orgId,
        String email,
        String externalUserId,
        AdminState state,
        ImsRole role
) {}
