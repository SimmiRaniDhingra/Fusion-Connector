package com.foxit.fusion.adminportal.infrastructure.repository;

import com.foxit.fusion.adminportal.domain.model.AuditEntry;
import com.foxit.fusion.adminportal.domain.repository.AuditEntryRepository;
import com.foxit.fusion.adminportal.infrastructure.entity.AuditEntryEntity;
import com.foxit.fusion.adminportal.infrastructure.entity.AuditEntryMapper;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

@Repository
public class PostgresAuditEntryRepository implements AuditEntryRepository {

    private final JpaAuditEntryRepository jpa;
    private final AuditEntryMapper mapper;

    public PostgresAuditEntryRepository(JpaAuditEntryRepository jpa, AuditEntryMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    public List<AuditEntry> findAllByTenantId(String tenantId) {
        return jpa.findByTenantId(tenantId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<AuditEntry> findAllByOrgId(String orgId) {
        return jpa.findByOrgId(orgId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public AuditEntry save(AuditEntry entry) {
        AuditEntryEntity entity = mapper.toEntity(entry);
        return mapper.toDomain(jpa.save(entity));
    }
}

interface JpaAuditEntryRepository extends JpaRepository<AuditEntryEntity, String> {
    List<AuditEntryEntity> findByTenantId(String tenantId);
    List<AuditEntryEntity> findByOrgId(String orgId);
}
