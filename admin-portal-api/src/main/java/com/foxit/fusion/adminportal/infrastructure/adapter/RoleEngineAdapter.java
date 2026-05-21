package com.foxit.fusion.adminportal.infrastructure.adapter;

import com.foxit.fusion.adminportal.domain.model.ImsRole;
import com.foxit.fusion.adminportal.domain.model.RoleMap;
import com.foxit.fusion.adminportal.domain.port.RoleResolverPort;
import org.springframework.stereotype.Component;

@Component
public class RoleEngineAdapter implements RoleResolverPort {

    @Override
    public ImsRole resolveRole(String externalRole, RoleMap roleMap) {
        if (roleMap.mappings() != null && roleMap.mappings().containsKey(externalRole)) {
            return roleMap.mappings().get(externalRole);
        }
        return roleMap.defaultRole();
    }
}
