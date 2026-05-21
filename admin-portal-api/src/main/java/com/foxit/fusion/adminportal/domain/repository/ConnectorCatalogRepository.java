package com.foxit.fusion.adminportal.domain.repository;

import com.foxit.fusion.adminportal.domain.model.ConnectorCatalog;

import java.util.List;
import java.util.Optional;

public interface ConnectorCatalogRepository {
    List<ConnectorCatalog> findAllActive();
    Optional<ConnectorCatalog> findById(String id);
    Optional<ConnectorCatalog> findByCrmSlug(String crmSlug);
}
