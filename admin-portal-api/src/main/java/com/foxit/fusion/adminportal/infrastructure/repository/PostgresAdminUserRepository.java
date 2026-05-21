package com.foxit.fusion.adminportal.infrastructure.repository;

import com.foxit.fusion.adminportal.domain.model.AdminUser;
import com.foxit.fusion.adminportal.domain.repository.AdminUserRepository;
import com.foxit.fusion.adminportal.infrastructure.entity.AdminUserEntity;
import com.foxit.fusion.adminportal.infrastructure.entity.AdminUserMapper;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class PostgresAdminUserRepository implements AdminUserRepository {

    private final JpaAdminUserRepository jpa;
    private final AdminUserMapper mapper;

    public PostgresAdminUserRepository(JpaAdminUserRepository jpa, AdminUserMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    public Optional<AdminUser> findById(String id) {
        return jpa.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<AdminUser> findAllByTenantId(String tenantId) {
        return jpa.findByTenantId(tenantId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<AdminUser> findAllByOrgId(String orgId) {
        return jpa.findByOrgId(orgId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public AdminUser save(AdminUser adminUser) {
        AdminUserEntity entity = jpa.findById(adminUser.id())
                .orElseGet(AdminUserEntity::new);
        entity.setId(adminUser.id());
        entity.setTenantId(adminUser.tenantId());
        entity.setOrgId(adminUser.orgId());
        entity.setEmail(adminUser.email());
        entity.setExternalUserId(adminUser.externalUserId());
        entity.setState(adminUser.state().name());
        entity.setRole(adminUser.role().name());
        return mapper.toDomain(jpa.save(entity));
    }
}

interface JpaAdminUserRepository extends JpaRepository<AdminUserEntity, String> {
    List<AdminUserEntity> findByTenantId(String tenantId);
    List<AdminUserEntity> findByOrgId(String orgId);
}
