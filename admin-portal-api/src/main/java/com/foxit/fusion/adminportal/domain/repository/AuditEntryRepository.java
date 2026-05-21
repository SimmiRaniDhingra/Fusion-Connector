package com.foxit.fusion.adminportal.domain.repository;

import com.foxit.fusion.adminportal.domain.model.AuditEntry;

import java.util.List;

public interface AuditEntryRepository {
    List<AuditEntry> findAllByTenantId(String tenantId);
    List<AuditEntry> findAllByOrgId(String orgId);
    AuditEntry save(AuditEntry entry);
}
