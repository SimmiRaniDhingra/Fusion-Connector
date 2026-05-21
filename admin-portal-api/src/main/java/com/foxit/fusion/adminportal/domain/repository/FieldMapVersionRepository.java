package com.foxit.fusion.adminportal.domain.repository;

import com.foxit.fusion.adminportal.domain.model.FieldMapVersion;

import java.util.List;
import java.util.Optional;

public interface FieldMapVersionRepository {
    FieldMapVersion save(FieldMapVersion version);
    Optional<FieldMapVersion> findById(String id);
    List<FieldMapVersion> findAllByFieldMapId(String fieldMapId);
    Optional<FieldMapVersion> findActiveByFieldMapId(String fieldMapId);
    Optional<FieldMapVersion> findByFieldMapIdAndVersion(String fieldMapId, int version);
    void deactivateAllByFieldMapId(String fieldMapId);
}
