package com.foxit.fusion.adminportal.application.command.orgconnector;

import com.foxit.fusion.adminportal.application.exceptionhandler.ConnectorNotFoundException;
import com.foxit.fusion.adminportal.application.exceptionhandler.DuplicateConnectorException;
import com.foxit.fusion.adminportal.domain.model.ConnectorCatalog;
import com.foxit.fusion.adminportal.domain.model.OrgConnector;
import com.foxit.fusion.adminportal.domain.repository.ConnectorCatalogRepository;
import com.foxit.fusion.adminportal.domain.repository.OrgConnectorRepository;
import com.foxit.fusion.adminportal.domain.repository.OrgRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class EnableConnectorCommandHandler {

    private final OrgConnectorRepository orgConnectorRepository;
    private final ConnectorCatalogRepository connectorCatalogRepository;
    private final OrgRepository orgRepository;

    public EnableConnectorCommandHandler(OrgConnectorRepository orgConnectorRepository,
                                         ConnectorCatalogRepository connectorCatalogRepository,
                                         OrgRepository orgRepository) {
        this.orgConnectorRepository = orgConnectorRepository;
        this.connectorCatalogRepository = connectorCatalogRepository;
        this.orgRepository = orgRepository;
    }

    public EnableConnectorResponse handle(EnableConnectorCommand command) {
        // Verify connector exists in catalog
        ConnectorCatalog catalog = connectorCatalogRepository.findByCrmSlug(command.getCrmSlug())
                .orElseThrow(() -> new ConnectorNotFoundException(command.getCrmSlug()));

        // Check for duplicate
        orgConnectorRepository.findByOrgIdAndCrmSlug(command.getOrgId(), command.getCrmSlug())
                .ifPresent(existing -> { throw new DuplicateConnectorException(command.getCrmSlug()); });

        // Determine enabled objects (default to all if not specified)
        List<String> objects = (command.getEnabledObjects() != null && !command.getEnabledObjects().isEmpty())
                ? command.getEnabledObjects()
                : catalog.enabledObjects();

        String id = UUID.randomUUID().toString();
        String mode = command.getConnectionMode() != null ? command.getConnectionMode() : "ORG_LEVEL";

        OrgConnector connector = new OrgConnector(
                id, command.getTenantId(), command.getOrgId(), catalog.id(),
                command.getCrmSlug(), mode, "PENDING_AUTH", objects,
                null, null, null, null, null
        );

        OrgConnector saved = orgConnectorRepository.save(connector);

        // Bump org connector_count
        orgRepository.findById(command.getOrgId()).ifPresent(org -> {
            com.foxit.fusion.adminportal.domain.model.Org updated = new com.foxit.fusion.adminportal.domain.model.Org(
                    org.id(), org.tenantId(), org.externalOrgId(), org.name(), org.status(),
                    org.connectorCount() + 1, org.createdAt()
            );
            orgRepository.save(updated);
        });

        return new EnableConnectorResponse(
                saved.id(), saved.orgId(), saved.crmSlug(), catalog.displayName(),
                saved.connectionMode(), saved.status(), saved.enabledObjects(),
                saved.createdAt() != null ? saved.createdAt().toString() : null
        );
    }
}
