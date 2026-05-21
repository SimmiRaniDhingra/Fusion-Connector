package com.foxit.fusion.adminportal.domain.event;

import com.foxit.fusion.adminportal.domain.model.ImsRole;

public record AdminRoleChangedEvent(
        String adminUserId,
        String tenantId,
        String action,
        ImsRole role
) {}
