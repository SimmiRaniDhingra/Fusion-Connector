package com.foxit.fusion.adminportal.domain.model;

public record Tenant(
        String id,
        String name,
        String contactEmail,
        String status,
        String webhookUrl,
        String createdAt,
        String updatedAt
) {}
