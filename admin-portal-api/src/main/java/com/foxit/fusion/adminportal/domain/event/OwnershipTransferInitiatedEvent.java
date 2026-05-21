package com.foxit.fusion.adminportal.domain.event;

public record OwnershipTransferInitiatedEvent(String tenantId, String newOwnerAdminId) {}
