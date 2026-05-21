package com.foxit.fusion.adminportal.domain.event;

public record AdminInvitedEvent(
        String adminUserId,
        String tenantId,
        String email,
        String inviteToken
) {}
