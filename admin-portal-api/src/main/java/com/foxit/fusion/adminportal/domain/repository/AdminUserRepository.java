package com.foxit.fusion.adminportal.domain.repository;

import com.foxit.fusion.adminportal.domain.model.AdminUser;

import java.util.List;
import java.util.Optional;

public interface AdminUserRepository {
    Optional<AdminUser> findById(String id);
    List<AdminUser> findAllByTenantId(String tenantId);
    List<AdminUser> findAllByOrgId(String orgId);
    AdminUser save(AdminUser adminUser);
}
