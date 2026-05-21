package com.foxit.fusion.adminportal.infrastructure.repository;

import com.foxit.fusion.adminportal.domain.model.OrgConnector;
import com.foxit.fusion.adminportal.domain.repository.OrgConnectorRepository;
import com.foxit.fusion.adminportal.infrastructure.entity.OrgConnectorEntity;
import com.foxit.fusion.adminportal.infrastructure.entity.OrgConnectorMapper;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class PostgresOrgConnectorRepository implements OrgConnectorRepository {

    private final JpaOrgConnectorRepository jpa;
    private final OrgConnectorMapper mapper;

    public PostgresOrgConnectorRepository(JpaOrgConnectorRepository jpa, OrgConnectorMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    public OrgConnector save(OrgConnector connector) {
        OrgConnectorEntity entity = jpa.findById(connector.id()).orElseGet(OrgConnectorEntity::new);
        entity.setId(connector.id());
        entity.setTenantId(connector.tenantId());
        entity.setOrgId(connector.orgId());
        entity.setConnectorId(connector.connectorId());
        entity.setCrmSlug(connector.crmSlug());
        entity.setConnectionMode(connector.connectionMode());
        entity.setStatus(connector.status());
        entity.setEnabledObjectsJson(toJson(connector.enabledObjects()));
        entity.setAccountToken(connector.accountToken());
        entity.setLastSyncedAt(connector.lastSyncedAt());
        entity.setErrorMessage(connector.errorMessage());
        return mapper.toDomain(jpa.save(entity));
    }

    @Override
    public Optional<OrgConnector> findById(String id) {
        return jpa.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<OrgConnector> findAllByOrgId(String orgId) {
        return jpa.findByOrgId(orgId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<OrgConnector> findAllByTenantId(String tenantId) {
        return jpa.findByTenantId(tenantId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<OrgConnector> findByOrgIdAndCrmSlug(String orgId, String crmSlug) {
        return jpa.findByOrgIdAndCrmSlug(orgId, crmSlug).map(mapper::toDomain);
    }

    @Override
    public void deleteById(String id) {
        jpa.deleteById(id);
    }

    private String toJson(List<String> list) {
        if (list == null || list.isEmpty()) return "[]";
        try {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                sb.append("\"").append(list.get(i)).append("\"");
                if (i < list.size() - 1) sb.append(",");
            }
            sb.append("]");
            return sb.toString();
        } catch (Exception e) {
            return "[]";
        }
    }
}

interface JpaOrgConnectorRepository extends JpaRepository<OrgConnectorEntity, String> {
    List<OrgConnectorEntity> findByOrgId(String orgId);
    List<OrgConnectorEntity> findByTenantId(String tenantId);
    Optional<OrgConnectorEntity> findByOrgIdAndCrmSlug(String orgId, String crmSlug);
}
