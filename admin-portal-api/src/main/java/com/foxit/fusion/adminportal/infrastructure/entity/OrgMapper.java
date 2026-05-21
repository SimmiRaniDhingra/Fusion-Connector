package com.foxit.fusion.adminportal.infrastructure.entity;

import com.foxit.fusion.adminportal.domain.model.Org;
import org.springframework.stereotype.Component;

@Component
public class OrgMapper {

    public OrgEntity toEntity(Org domain) {
        OrgEntity entity = new OrgEntity();
        entity.setId(domain.id());
        entity.setTenantId(domain.tenantId());
        entity.setExternalOrgId(domain.externalOrgId());
        entity.setName(domain.name());
        entity.setStatus(domain.status());
        return entity;
    }

    public Org toDomain(OrgEntity entity) {
        return new Org(
                entity.getId(),
                entity.getTenantId(),
                entity.getExternalOrgId(),
                entity.getName(),
                entity.getStatus(),
                entity.getConnectorCount(),
                entity.getCreatedAt() != null ? entity.getCreatedAt().toString() : null
        );
    }
}
