package com.foxit.fusion.adminportal.infrastructure.repository;

import com.foxit.fusion.adminportal.domain.model.FieldMap;
import com.foxit.fusion.adminportal.domain.repository.FieldMapRepository;
import com.foxit.fusion.adminportal.infrastructure.entity.FieldMapEntity;
import com.foxit.fusion.adminportal.infrastructure.entity.FieldMapMapper;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class PostgresFieldMapRepository implements FieldMapRepository {

    private final JpaFieldMapRepository jpa;
    private final FieldMapMapper mapper;

    public PostgresFieldMapRepository(JpaFieldMapRepository jpa, FieldMapMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    public FieldMap save(FieldMap fieldMap) {
        FieldMapEntity entity = jpa.findById(fieldMap.id()).orElseGet(FieldMapEntity::new);
        entity.setId(fieldMap.id());
        entity.setTenantId(fieldMap.tenantId());
        entity.setOrgId(fieldMap.orgId());
        entity.setConnectorId(fieldMap.connectorId());
        entity.setCurrentVersion(fieldMap.currentVersion());
        return mapper.toDomain(jpa.save(entity));
    }

    @Override
    public Optional<FieldMap> findById(String id) {
        return jpa.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<FieldMap> findByOrgIdAndConnectorId(String orgId, String connectorId) {
        return jpa.findByOrgIdAndConnectorId(orgId, connectorId).map(mapper::toDomain);
    }
}

interface JpaFieldMapRepository extends JpaRepository<FieldMapEntity, String> {
    Optional<FieldMapEntity> findByOrgIdAndConnectorId(String orgId, String connectorId);
}
