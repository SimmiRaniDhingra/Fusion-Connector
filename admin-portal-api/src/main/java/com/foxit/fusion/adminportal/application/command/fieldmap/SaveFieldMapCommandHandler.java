package com.foxit.fusion.adminportal.application.command.fieldmap;

import com.foxit.fusion.adminportal.application.exceptionhandler.OrgConnectorNotFoundException;
import com.foxit.fusion.adminportal.domain.model.FieldMap;
import com.foxit.fusion.adminportal.domain.model.FieldMapVersion;
import com.foxit.fusion.adminportal.domain.repository.FieldMapRepository;
import com.foxit.fusion.adminportal.domain.repository.FieldMapVersionRepository;
import com.foxit.fusion.adminportal.domain.repository.OrgConnectorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SaveFieldMapCommandHandler {

    private final FieldMapRepository fieldMapRepository;
    private final FieldMapVersionRepository fieldMapVersionRepository;
    private final OrgConnectorRepository orgConnectorRepository;

    public SaveFieldMapCommandHandler(FieldMapRepository fieldMapRepository,
                                      FieldMapVersionRepository fieldMapVersionRepository,
                                      OrgConnectorRepository orgConnectorRepository) {
        this.fieldMapRepository = fieldMapRepository;
        this.fieldMapVersionRepository = fieldMapVersionRepository;
        this.orgConnectorRepository = orgConnectorRepository;
    }

    @Transactional
    public SaveFieldMapResponse handle(SaveFieldMapCommand command) {
        // Verify the org_connector exists
        orgConnectorRepository.findById(command.getConnectorId())
                .orElseThrow(() -> new OrgConnectorNotFoundException(command.getConnectorId()));

        // Find or create the field map record
        FieldMap fieldMap = fieldMapRepository
                .findByOrgIdAndConnectorId(command.getOrgId(), command.getConnectorId())
                .orElse(null);

        int nextVersion;
        String fieldMapId;

        if (fieldMap == null) {
            fieldMapId = UUID.randomUUID().toString();
            nextVersion = 1;
            FieldMap newMap = new FieldMap(fieldMapId, command.getTenantId(),
                    command.getOrgId(), command.getConnectorId(), nextVersion, null, null);
            fieldMapRepository.save(newMap);
        } else {
            fieldMapId = fieldMap.id();
            nextVersion = fieldMap.currentVersion() + 1;

            // Deactivate old versions
            fieldMapVersionRepository.deactivateAllByFieldMapId(fieldMapId);

            // Update current_version
            FieldMap updated = new FieldMap(fieldMap.id(), fieldMap.tenantId(),
                    fieldMap.orgId(), fieldMap.connectorId(), nextVersion, fieldMap.createdAt(), null);
            fieldMapRepository.save(updated);
        }

        // Save new version
        FieldMapVersion version = new FieldMapVersion(
                UUID.randomUUID().toString(), fieldMapId, command.getTenantId(),
                nextVersion, command.getEntries(), command.getCreatedBy(),
                command.getChangeNote(), true, null
        );
        FieldMapVersion saved = fieldMapVersionRepository.save(version);

        return new SaveFieldMapResponse(fieldMapId, saved.id(), nextVersion, saved.entries(), saved.createdAt().toString());
    }
}
