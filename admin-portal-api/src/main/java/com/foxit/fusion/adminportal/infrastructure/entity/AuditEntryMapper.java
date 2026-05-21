package com.foxit.fusion.adminportal.infrastructure.entity;

import com.foxit.fusion.adminportal.domain.model.AuditEntry;
import org.springframework.stereotype.Component;

@Component
public class AuditEntryMapper {

    public AuditEntryEntity toEntity(AuditEntry domain) {
        AuditEntryEntity entity = new AuditEntryEntity();
        entity.setId(domain.id());
        entity.setTenantId(domain.tenantId());
        entity.setActorUserId(domain.actorUserId());
        entity.setAction(domain.action());
        entity.setTargetUserId(domain.targetUserId());
        entity.setOrgId(domain.orgId());
        entity.setCreatedAt(domain.createdAt());
        return entity;
    }

    public AuditEntry toDomain(AuditEntryEntity entity) {
        return new AuditEntry(
                entity.getId(),
                entity.getTenantId(),
                entity.getActorUserId(),
                entity.getAction(),
                entity.getTargetUserId(),
                entity.getOrgId(),
                entity.getCreatedAt()
        );
    }
}
