package com.foxit.fusion.adminportal.infrastructure.entity;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foxit.fusion.adminportal.domain.model.OrgConnector;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class OrgConnectorMapper {

    private final ObjectMapper objectMapper;

    public OrgConnectorMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public OrgConnector toDomain(OrgConnectorEntity entity) {
        List<String> objects = parseList(entity.getEnabledObjectsJson());
        return new OrgConnector(
                entity.getId(),
                entity.getTenantId(),
                entity.getOrgId(),
                entity.getConnectorId(),
                entity.getCrmSlug(),
                entity.getConnectionMode(),
                entity.getStatus(),
                objects,
                entity.getAccountToken(),
                entity.getLastSyncedAt(),
                entity.getErrorMessage(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public OrgConnectorEntity toEntity(OrgConnector domain) {
        OrgConnectorEntity entity = new OrgConnectorEntity();
        entity.setId(domain.id());
        entity.setTenantId(domain.tenantId());
        entity.setOrgId(domain.orgId());
        entity.setConnectorId(domain.connectorId());
        entity.setCrmSlug(domain.crmSlug());
        entity.setConnectionMode(domain.connectionMode());
        entity.setStatus(domain.status());
        entity.setEnabledObjectsJson(toJson(domain.enabledObjects()));
        entity.setAccountToken(domain.accountToken());
        entity.setLastSyncedAt(domain.lastSyncedAt());
        entity.setErrorMessage(domain.errorMessage());
        return entity;
    }

    private List<String> parseList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private String toJson(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list == null ? Collections.emptyList() : list);
        } catch (Exception e) {
            return "[]";
        }
    }
}
