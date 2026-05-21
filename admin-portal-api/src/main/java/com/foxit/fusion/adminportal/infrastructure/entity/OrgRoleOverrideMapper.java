package com.foxit.fusion.adminportal.infrastructure.entity;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foxit.fusion.adminportal.domain.model.ImsRole;
import com.foxit.fusion.adminportal.domain.model.OrgRoleOverride;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Component
public class OrgRoleOverrideMapper {

    private final ObjectMapper objectMapper;

    public OrgRoleOverrideMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public OrgRoleOverrideEntity toEntity(OrgRoleOverride domain) {
        OrgRoleOverrideEntity entity = new OrgRoleOverrideEntity();
        entity.setId(domain.id());
        entity.setTenantId(domain.tenantId());
        entity.setOrgId(domain.orgId());

        try {
            Map<String, String> stringMap = new HashMap<>();
            domain.mappings().forEach((k, v) -> stringMap.put(k, v.name()));
            entity.setMappingsJson(objectMapper.writeValueAsString(stringMap));
        } catch (JsonProcessingException e) {
            entity.setMappingsJson("{}");
        }

        return entity;
    }

    public OrgRoleOverride toDomain(OrgRoleOverrideEntity entity) {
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

        return new OrgRoleOverride(
                entity.getId(),
                entity.getTenantId(),
                entity.getOrgId(),
                mappings
        );
    }
}
