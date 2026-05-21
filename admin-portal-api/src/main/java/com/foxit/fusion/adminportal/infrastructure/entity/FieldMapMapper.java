package com.foxit.fusion.adminportal.infrastructure.entity;

import com.foxit.fusion.adminportal.domain.model.FieldMap;
import org.springframework.stereotype.Component;

@Component
public class FieldMapMapper {

    public FieldMap toDomain(FieldMapEntity entity) {
        return new FieldMap(
                entity.getId(),
                entity.getTenantId(),
                entity.getOrgId(),
                entity.getConnectorId(),
                entity.getCurrentVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public FieldMapEntity toEntity(FieldMap domain) {
        FieldMapEntity entity = new FieldMapEntity();
        entity.setId(domain.id());
        entity.setTenantId(domain.tenantId());
        entity.setOrgId(domain.orgId());
        entity.setConnectorId(domain.connectorId());
        entity.setCurrentVersion(domain.currentVersion());
        return entity;
    }
}
