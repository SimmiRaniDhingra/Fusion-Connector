package com.foxit.fusion.adminportal.application.query.fieldmap;

import com.foxit.fusion.adminportal.application.exceptionhandler.FieldMapNotFoundException;
import com.foxit.fusion.adminportal.domain.model.FieldMap;
import com.foxit.fusion.adminportal.domain.model.FieldMapVersion;
import com.foxit.fusion.adminportal.domain.repository.FieldMapRepository;
import com.foxit.fusion.adminportal.domain.repository.FieldMapVersionRepository;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class GetFieldMapQueryHandler {

    private final FieldMapRepository fieldMapRepository;
    private final FieldMapVersionRepository fieldMapVersionRepository;

    public GetFieldMapQueryHandler(FieldMapRepository fieldMapRepository,
                                   FieldMapVersionRepository fieldMapVersionRepository) {
        this.fieldMapRepository = fieldMapRepository;
        this.fieldMapVersionRepository = fieldMapVersionRepository;
    }

    public FieldMapResponse handle(GetFieldMapQuery query) {
        FieldMap fieldMap = fieldMapRepository
                .findByOrgIdAndConnectorId(query.getOrgId(), query.getConnectorId())
                .orElseThrow(() -> new FieldMapNotFoundException(query.getOrgId(), query.getConnectorId()));

        List<Map<String, Object>> entries = fieldMapVersionRepository
                .findActiveByFieldMapId(fieldMap.id())
                .map(FieldMapVersion::entries)
                .orElse(Collections.emptyList());

        return new FieldMapResponse(
                fieldMap.id(), fieldMap.orgId(), fieldMap.connectorId(),
                fieldMap.currentVersion(), entries,
                fieldMap.updatedAt() != null ? fieldMap.updatedAt().toString() : null
        );
    }

    public List<FieldMapVersionResponse> handleVersions(String orgId, String connectorId) {
        FieldMap fieldMap = fieldMapRepository
                .findByOrgIdAndConnectorId(orgId, connectorId)
                .orElseThrow(() -> new FieldMapNotFoundException(orgId, connectorId));

        return fieldMapVersionRepository.findAllByFieldMapId(fieldMap.id())
                .stream()
                .map(v -> new FieldMapVersionResponse(
                        v.id(), v.fieldMapId(), v.version(), v.entries(),
                        v.createdBy(), v.changeNote(), v.isActive(),
                        v.createdAt() != null ? v.createdAt().toString() : null
                ))
                .toList();
    }
}
