package com.foxit.fusion.adminportal.domain.repository;

import com.foxit.fusion.adminportal.domain.model.OrgRoleOverride;

import java.util.List;
import java.util.Optional;

public interface OrgRoleOverrideRepository {
    List<OrgRoleOverride> findAllByTenantId(String tenantId);
    Optional<OrgRoleOverride> findByTenantIdAndOrgId(String tenantId, String orgId);
    OrgRoleOverride save(OrgRoleOverride override);
    void deleteByTenantIdAndOrgId(String tenantId, String orgId);
}
