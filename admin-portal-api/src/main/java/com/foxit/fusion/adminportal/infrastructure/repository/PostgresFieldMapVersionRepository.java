package com.foxit.fusion.adminportal.infrastructure.repository;

import com.foxit.fusion.adminportal.domain.model.FieldMapVersion;
import com.foxit.fusion.adminportal.domain.repository.FieldMapVersionRepository;
import com.foxit.fusion.adminportal.infrastructure.entity.FieldMapVersionEntity;
import com.foxit.fusion.adminportal.infrastructure.entity.FieldMapVersionMapper;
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
public class PostgresFieldMapVersionRepository implements FieldMapVersionRepository {

    private final JpaFieldMapVersionRepository jpa;
    private final FieldMapVersionMapper mapper;

    public PostgresFieldMapVersionRepository(JpaFieldMapVersionRepository jpa, FieldMapVersionMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Override
    public FieldMapVersion save(FieldMapVersion version) {
        FieldMapVersionEntity entity = jpa.findById(version.id()).orElseGet(FieldMapVersionEntity::new);
        entity.setId(version.id());
        entity.setFieldMapId(version.fieldMapId());
        entity.setTenantId(version.tenantId());
        entity.setVersion(version.version());
        entity.setEntriesJson(toJson(version.entries()));
        entity.setCreatedBy(version.createdBy());
        entity.setChangeNote(version.changeNote());
        entity.setActive(version.isActive());
        return mapper.toDomain(jpa.save(entity));
    }

    @Override
    public Optional<FieldMapVersion> findById(String id) {
        return jpa.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<FieldMapVersion> findAllByFieldMapId(String fieldMapId) {
        return jpa.findByFieldMapIdOrderByVersionDesc(fieldMapId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<FieldMapVersion> findActiveByFieldMapId(String fieldMapId) {
        return jpa.findByFieldMapIdAndActiveTrue(fieldMapId).map(mapper::toDomain);
    }

    @Override
    public Optional<FieldMapVersion> findByFieldMapIdAndVersion(String fieldMapId, int version) {
        return jpa.findByFieldMapIdAndVersion(fieldMapId, version).map(mapper::toDomain);
    }

    @Override
    @Transactional
    public void deactivateAllByFieldMapId(String fieldMapId) {
        jpa.deactivateAll(fieldMapId);
    }

    private String toJson(List<java.util.Map<String, Object>> entries) {
        try {
            if (entries == null || entries.isEmpty()) return "[]";
            com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
            return om.writeValueAsString(entries);
        } catch (Exception e) {
            return "[]";
        }
    }
}

interface JpaFieldMapVersionRepository extends JpaRepository<FieldMapVersionEntity, String> {
    List<FieldMapVersionEntity> findByFieldMapIdOrderByVersionDesc(String fieldMapId);
    Optional<FieldMapVersionEntity> findByFieldMapIdAndActiveTrue(String fieldMapId);
    Optional<FieldMapVersionEntity> findByFieldMapIdAndVersion(String fieldMapId, int version);

    @Modifying
    @Query("UPDATE FieldMapVersionEntity fmv SET fmv.active = false WHERE fmv.fieldMapId = :fieldMapId")
    void deactivateAll(@Param("fieldMapId") String fieldMapId);
}
