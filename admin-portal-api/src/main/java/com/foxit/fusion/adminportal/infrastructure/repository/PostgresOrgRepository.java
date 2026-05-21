package com.foxit.fusion.adminportal.infrastructure.repository;

import com.foxit.fusion.adminportal.domain.model.Org;
import com.foxit.fusion.adminportal.domain.repository.OrgRepository;
import com.foxit.fusion.adminportal.infrastructure.entity.OrgEntity;
import com.foxit.fusion.adminportal.infrastructure.entity.OrgMapper;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class PostgresOrgRepository implements OrgRepository {

    private final JpaOrgRepository jpa;
    private final OrgMapper mapper;

    public PostgresOrgRepository(JpaOrgRepository jpa, OrgMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    public Optional<Org> findById(String id) {
        return jpa.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Org> findAllByTenantId(String tenantId) {
        return jpa.findByTenantId(tenantId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Org save(Org org) {
        OrgEntity entity = jpa.findById(org.id()).orElseGet(OrgEntity::new);
        entity.setId(org.id());
        entity.setTenantId(org.tenantId());
        entity.setExternalOrgId(org.externalOrgId());
        entity.setName(org.name());
        entity.setStatus(org.status());
        return mapper.toDomain(jpa.save(entity));
    }
}

interface JpaOrgRepository extends JpaRepository<OrgEntity, String> {
    List<OrgEntity> findByTenantId(String tenantId);
}
