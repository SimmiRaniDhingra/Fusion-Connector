package com.foxit.fusion.adminportal.domain.repository;

import com.foxit.fusion.adminportal.domain.model.Org;

import java.util.List;
import java.util.Optional;

public interface OrgRepository {
    Optional<Org> findById(String id);
    List<Org> findAllByTenantId(String tenantId);
    Org save(Org org);
}
