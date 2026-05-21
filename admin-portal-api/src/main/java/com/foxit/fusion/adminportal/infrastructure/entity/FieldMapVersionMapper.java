package com.foxit.fusion.adminportal.infrastructure.entity;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foxit.fusion.adminportal.domain.model.FieldMapVersion;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class FieldMapVersionMapper {

    private final ObjectMapper objectMapper;

    public FieldMapVersionMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public FieldMapVersion toDomain(FieldMapVersionEntity entity) {
        List<Map<String, Object>> entries = parseEntries(entity.getEntriesJson());
        return new FieldMapVersion(
                entity.getId(),
                entity.getFieldMapId(),
                entity.getTenantId(),
                entity.getVersion(),
                entries,
                entity.getCreatedBy(),
                entity.getChangeNote(),
                entity.isActive(),
                entity.getCreatedAt()
        );
    }

    public FieldMapVersionEntity toEntity(FieldMapVersion domain) {
        FieldMapVersionEntity entity = new FieldMapVersionEntity();
        entity.setId(domain.id());
        entity.setFieldMapId(domain.fieldMapId());
        entity.setTenantId(domain.tenantId());
        entity.setVersion(domain.version());
        entity.setEntriesJson(toJson(domain.entries()));
        entity.setCreatedBy(domain.createdBy());
        entity.setChangeNote(domain.changeNote());
        entity.setActive(domain.isActive());
        return entity;
    }

    private List<Map<String, Object>> parseEntries(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private String toJson(List<Map<String, Object>> entries) {
        try {
            return objectMapper.writeValueAsString(entries == null ? Collections.emptyList() : entries);
        } catch (Exception e) {
            return "[]";
        }
    }
}
