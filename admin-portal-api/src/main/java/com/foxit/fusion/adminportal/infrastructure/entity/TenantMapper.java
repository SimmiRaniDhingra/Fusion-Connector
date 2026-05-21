package com.foxit.fusion.adminportal.infrastructure.entity;

import com.foxit.fusion.adminportal.domain.model.Tenant;
import org.springframework.stereotype.Component;

@Component
public class TenantMapper {

    public TenantEntity toEntity(Tenant domain) {
        TenantEntity entity = new TenantEntity();
        entity.setId(domain.id());
        entity.setName(domain.name());
        entity.setContactEmail(domain.contactEmail());
        entity.setStatus(domain.status());
        entity.setWebhookUrl(domain.webhookUrl());
        return entity;
    }

    public Tenant toDomain(TenantEntity entity) {
        return new Tenant(
                entity.getId(),
                entity.getName(),
                entity.getContactEmail(),
                entity.getStatus(),
                entity.getWebhookUrl(),
                entity.getCreatedAt() != null ? entity.getCreatedAt().toString() : null,
                entity.getUpdatedAt() != null ? entity.getUpdatedAt().toString() : null
        );
    }
}
