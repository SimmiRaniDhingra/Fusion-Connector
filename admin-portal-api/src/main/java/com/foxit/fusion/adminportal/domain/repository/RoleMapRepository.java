package com.foxit.fusion.adminportal.domain.repository;

import com.foxit.fusion.adminportal.domain.model.RoleMap;

import java.util.Optional;

public interface RoleMapRepository {
    Optional<RoleMap> findByTenantId(String tenantId);
    RoleMap save(RoleMap roleMap);
}
