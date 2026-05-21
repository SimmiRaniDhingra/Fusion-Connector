package com.foxit.fusion.adminportal.infrastructure.repository;

import com.foxit.fusion.adminportal.domain.model.ConnectorCatalog;
import com.foxit.fusion.adminportal.domain.repository.ConnectorCatalogRepository;
import com.foxit.fusion.adminportal.infrastructure.entity.ConnectorCatalogEntity;
import com.foxit.fusion.adminportal.infrastructure.entity.ConnectorCatalogMapper;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class PostgresConnectorCatalogRepository implements ConnectorCatalogRepository {

    private final JpaConnectorCatalogRepository jpa;
    private final ConnectorCatalogMapper mapper;

    public PostgresConnectorCatalogRepository(JpaConnectorCatalogRepository jpa, ConnectorCatalogMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    public List<ConnectorCatalog> findAllActive() {
        return jpa.findByActiveTrue().stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<ConnectorCatalog> findById(String id) {
        return jpa.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<ConnectorCatalog> findByCrmSlug(String crmSlug) {
        return jpa.findByCrmSlug(crmSlug).map(mapper::toDomain);
    }
}

interface JpaConnectorCatalogRepository extends JpaRepository<ConnectorCatalogEntity, String> {
    List<ConnectorCatalogEntity> findByActiveTrue();
    Optional<ConnectorCatalogEntity> findByCrmSlug(String crmSlug);
}
