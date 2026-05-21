package com.foxit.fusion.adminportal.application.command.orgconnector;

import com.foxit.fusion.adminportal.application.exceptionhandler.OrgConnectorNotFoundException;
import com.foxit.fusion.adminportal.domain.model.OrgConnector;
import com.foxit.fusion.adminportal.domain.repository.ConnectorCatalogRepository;
import com.foxit.fusion.adminportal.domain.repository.OrgConnectorRepository;
import com.foxit.fusion.adminportal.application.query.orgconnector.OrgConnectorResponse;
import org.springframework.stereotype.Service;

@Service
public class UpdateConnectorStatusCommandHandler {

    private final OrgConnectorRepository orgConnectorRepository;
    private final ConnectorCatalogRepository connectorCatalogRepository;

    public UpdateConnectorStatusCommandHandler(OrgConnectorRepository orgConnectorRepository,
                                               ConnectorCatalogRepository connectorCatalogRepository) {
        this.orgConnectorRepository = orgConnectorRepository;
        this.connectorCatalogRepository = connectorCatalogRepository;
    }

    public OrgConnectorResponse handle(UpdateConnectorStatusCommand command) {
        OrgConnector existing = orgConnectorRepository.findById(command.getConnectorId())
                .orElseThrow(() -> new OrgConnectorNotFoundException(command.getConnectorId()));

        OrgConnector updated = new OrgConnector(
                existing.id(), existing.tenantId(), existing.orgId(), existing.connectorId(),
                existing.crmSlug(), existing.connectionMode(),
                command.getStatus() != null ? command.getStatus() : existing.status(),
                existing.enabledObjects(), existing.accountToken(), existing.lastSyncedAt(),
                command.getErrorMessage(), existing.createdAt(), existing.updatedAt()
        );

        OrgConnector saved = orgConnectorRepository.save(updated);

        String displayName = connectorCatalogRepository.findById(saved.connectorId())
                .map(c -> c.displayName())
                .orElse(saved.crmSlug());

        return new OrgConnectorResponse(
                saved.id(), saved.orgId(), saved.tenantId(), saved.connectorId(), saved.crmSlug(),
                displayName, saved.connectionMode(), saved.status(), saved.enabledObjects(),
                saved.lastSyncedAt() != null ? saved.lastSyncedAt().toString() : null,
                saved.errorMessage(),
                saved.createdAt() != null ? saved.createdAt().toString() : null
        );
    }
}
