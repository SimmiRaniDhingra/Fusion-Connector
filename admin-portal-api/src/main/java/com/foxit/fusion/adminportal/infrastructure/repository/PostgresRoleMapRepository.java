package com.foxit.fusion.adminportal.infrastructure.repository;

import com.foxit.fusion.adminportal.domain.model.RoleMap;
import com.foxit.fusion.adminportal.domain.repository.RoleMapRepository;
import com.foxit.fusion.adminportal.infrastructure.entity.RoleMapEntity;
import com.foxit.fusion.adminportal.infrastructure.entity.RoleMapMapper;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class PostgresRoleMapRepository implements RoleMapRepository {

    private final JpaRoleMapRepository jpa;
    private final RoleMapMapper mapper;

    public PostgresRoleMapRepository(JpaRoleMapRepository jpa, RoleMapMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    public Optional<RoleMap> findByTenantId(String tenantId) {
        return jpa.findById(tenantId).map(mapper::toDomain);
    }

    @Override
    public RoleMap save(RoleMap roleMap) {
        RoleMapEntity entity = mapper.toEntity(roleMap);
        return mapper.toDomain(jpa.save(entity));
    }
}

interface JpaRoleMapRepository extends JpaRepository<RoleMapEntity, String> {}
