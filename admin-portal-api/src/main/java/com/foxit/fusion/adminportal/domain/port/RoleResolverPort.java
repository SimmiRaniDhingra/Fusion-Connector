package com.foxit.fusion.adminportal.domain.port;

import com.foxit.fusion.adminportal.domain.model.ImsRole;
import com.foxit.fusion.adminportal.domain.model.RoleMap;

public interface RoleResolverPort {
    ImsRole resolveRole(String externalRole, RoleMap roleMap);
}
