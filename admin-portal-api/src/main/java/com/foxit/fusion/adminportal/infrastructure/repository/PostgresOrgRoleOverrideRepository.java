package com.foxit.fusion.adminportal.infrastructure.repository;

import com.foxit.fusion.adminportal.domain.model.OrgRoleOverride;
import com.foxit.fusion.adminportal.domain.repository.OrgRoleOverrideRepository;
import com.foxit.fusion.adminportal.infrastructure.entity.OrgRoleOverrideEntity;
import com.foxit.fusion.adminportal.infrastructure.entity.OrgRoleOverrideMapper;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class PostgresOrgRoleOverrideRepository implements OrgRoleOverrideRepository {

    private final JpaOrgRoleOverrideRepository jpa;
    private final OrgRoleOverrideMapper mapper;

    public PostgresOrgRoleOverrideRepository(JpaOrgRoleOverrideRepository jpa,
                                             OrgRoleOverrideMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    public List<OrgRoleOverride> findAllByTenantId(String tenantId) {
        return jpa.findAllByTenantId(tenantId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<OrgRoleOverride> findByTenantIdAndOrgId(String tenantId, String orgId) {
        return jpa.findByTenantIdAndOrgId(tenantId, orgId).map(mapper::toDomain);
    }

    @Override
    public OrgRoleOverride save(OrgRoleOverride override) {
        OrgRoleOverrideEntity entity = mapper.toEntity(override);
        return mapper.toDomain(jpa.save(entity));
    }

    @Override
    @Transactional
    public void deleteByTenantIdAndOrgId(String tenantId, String orgId) {
        jpa.deleteByTenantIdAndOrgId(tenantId, orgId);
    }
}

interface JpaOrgRoleOverrideRepository extends JpaRepository<OrgRoleOverrideEntity, String> {
    List<OrgRoleOverrideEntity> findAllByTenantId(String tenantId);
    Optional<OrgRoleOverrideEntity> findByTenantIdAndOrgId(String tenantId, String orgId);

    @Modifying
    @Query("DELETE FROM OrgRoleOverrideEntity o WHERE o.tenantId = :tenantId AND o.orgId = :orgId")
    void deleteByTenantIdAndOrgId(@Param("tenantId") String tenantId, @Param("orgId") String orgId);
}
