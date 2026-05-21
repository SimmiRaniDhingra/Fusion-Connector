package com.foxit.fusion.adminportal.domain.repository;

import com.foxit.fusion.adminportal.domain.model.OrgConnector;

import java.util.List;
import java.util.Optional;

public interface OrgConnectorRepository {
    OrgConnector save(OrgConnector connector);
    Optional<OrgConnector> findById(String id);
    List<OrgConnector> findAllByOrgId(String orgId);
    List<OrgConnector> findAllByTenantId(String tenantId);
    Optional<OrgConnector> findByOrgIdAndCrmSlug(String orgId, String crmSlug);
    void deleteById(String id);
}
