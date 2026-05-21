package com.foxit.fusion.adminportal.application.query.rolemap;

import com.foxit.fusion.adminportal.domain.model.ImsRole;
import com.foxit.fusion.adminportal.domain.model.RoleMap;
import com.foxit.fusion.adminportal.domain.repository.RoleMapRepository;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
public class GetRoleMapQueryHandler {

    private final RoleMapRepository roleMapRepository;

    public GetRoleMapQueryHandler(RoleMapRepository roleMapRepository) {
        this.roleMapRepository = roleMapRepository;
    }

    public RoleMapResponse handle(GetRoleMapQuery query) {
        RoleMap roleMap = roleMapRepository.findByTenantId(query.getTenantId())
                .orElse(new RoleMap(query.getTenantId(), Collections.emptyMap(), ImsRole.ORG_USER, false));
        return new RoleMapResponse(roleMap.tenantId(), roleMap.mappings(), roleMap.defaultRole());
    }
}
