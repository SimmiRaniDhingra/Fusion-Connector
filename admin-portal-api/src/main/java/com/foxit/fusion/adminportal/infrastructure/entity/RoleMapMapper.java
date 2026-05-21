package com.foxit.fusion.adminportal.infrastructure.entity;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foxit.fusion.adminportal.domain.model.ImsRole;
import com.foxit.fusion.adminportal.domain.model.RoleMap;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Component
public class RoleMapMapper {

    private final ObjectMapper objectMapper;

    public RoleMapMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public RoleMapEntity toEntity(RoleMap domain) {
        RoleMapEntity entity = new RoleMapEntity();
        entity.setTenantId(domain.tenantId());
        entity.setDefaultRole(domain.defaultRole().name());
        entity.setAllowOrgAdminSelfAssign(domain.allowOrgAdminSelfAssign());

        try {
            Map<String, String> stringMap = new HashMap<>();
            domain.mappings().forEach((k, v) -> stringMap.put(k, v.name()));
            entity.setMappingsJson(objectMapper.writeValueAsString(stringMap));
        } catch (JsonProcessingException e) {
            entity.setMappingsJson("{}");
        }

        return entity;
    }

    public RoleMap toDomain(RoleMapEntity entity) {
        Map<String, ImsRole> mappings = Collections.emptyMap();
        try {
            Map<String, String> stringMap = objectMapper.readValue(
                    entity.getMappingsJson(), new TypeReference<Map<String, String>>() {});
            mappings = new HashMap<>();
            for (Map.Entry<String, String> entry : stringMap.entrySet()) {
                mappings.put(entry.getKey(), ImsRole.valueOf(entry.getValue()));
            }
        } catch (JsonProcessingException e) {
            // return empty map
        }

        return new RoleMap(
                entity.getTenantId(),
                mappings,
                ImsRole.valueOf(entity.getDefaultRole()),
                entity.isAllowOrgAdminSelfAssign()
        );
    }
}
