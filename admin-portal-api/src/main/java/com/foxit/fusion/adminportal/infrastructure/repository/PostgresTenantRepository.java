package com.foxit.fusion.adminportal.infrastructure.repository;

import com.foxit.fusion.adminportal.domain.model.Tenant;
import com.foxit.fusion.adminportal.domain.repository.TenantRepository;
import com.foxit.fusion.adminportal.infrastructure.entity.TenantEntity;
import com.foxit.fusion.adminportal.infrastructure.entity.TenantMapper;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class PostgresTenantRepository implements TenantRepository {

    private final JpaTenantRepository jpa;
    private final TenantMapper mapper;

    public PostgresTenantRepository(JpaTenantRepository jpa, TenantMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    public Optional<Tenant> findById(String id) {
        return jpa.findById(id).map(mapper::toDomain);
    }

    @Override
    public Tenant save(Tenant tenant) {
        TenantEntity entity = jpa.findById(tenant.id())
                .orElseGet(TenantEntity::new);
        entity.setId(tenant.id());
        entity.setName(tenant.name());
        entity.setContactEmail(tenant.contactEmail());
        entity.setStatus(tenant.status());
        entity.setWebhookUrl(tenant.webhookUrl());
        return mapper.toDomain(jpa.save(entity));
    }

    @Override
    public boolean existsByName(String name) {
        return jpa.existsByName(name);
    }
}

interface JpaTenantRepository extends JpaRepository<TenantEntity, String> {
    boolean existsByName(String name);
}
