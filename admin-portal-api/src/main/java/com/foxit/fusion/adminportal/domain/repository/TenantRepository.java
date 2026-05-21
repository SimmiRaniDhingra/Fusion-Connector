package com.foxit.fusion.adminportal.domain.repository;

import com.foxit.fusion.adminportal.domain.model.Tenant;

import java.util.Optional;

public interface TenantRepository {
    Optional<Tenant> findById(String id);
    Tenant save(Tenant tenant);
    boolean existsByName(String name);
}
