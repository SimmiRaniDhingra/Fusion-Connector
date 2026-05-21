package com.foxit.fusion.adminportal.domain.repository;

import com.foxit.fusion.adminportal.domain.model.FieldMap;

import java.util.Optional;

public interface FieldMapRepository {
    FieldMap save(FieldMap fieldMap);
    Optional<FieldMap> findById(String id);
    Optional<FieldMap> findByOrgIdAndConnectorId(String orgId, String connectorId);
}
