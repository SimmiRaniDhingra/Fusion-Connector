package com.foxit.fusion.adminportal.infrastructure.entity;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foxit.fusion.adminportal.domain.model.ConnectorCatalog;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class ConnectorCatalogMapper {

    private final ObjectMapper objectMapper;

    public ConnectorCatalogMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ConnectorCatalog toDomain(ConnectorCatalogEntity entity) {
        List<String> objects = parseList(entity.getEnabledObjectsJson());
        return new ConnectorCatalog(
                entity.getId(),
                entity.getCrmSlug(),
                entity.getDisplayName(),
                entity.getTier(),
                entity.getAuthType(),
                objects,
                entity.getLogoUrl(),
                entity.isActive()
        );
    }

    private List<String> parseList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
