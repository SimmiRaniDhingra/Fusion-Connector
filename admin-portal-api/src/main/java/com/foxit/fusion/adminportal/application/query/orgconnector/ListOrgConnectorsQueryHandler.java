package com.foxit.fusion.adminportal.application.query.orgconnector;

import com.foxit.fusion.adminportal.domain.model.OrgConnector;
import com.foxit.fusion.adminportal.domain.repository.ConnectorCatalogRepository;
import com.foxit.fusion.adminportal.domain.repository.OrgConnectorRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ListOrgConnectorsQueryHandler {

    private final OrgConnectorRepository orgConnectorRepository;
    private final ConnectorCatalogRepository connectorCatalogRepository;

    public ListOrgConnectorsQueryHandler(OrgConnectorRepository orgConnectorRepository,
                                         ConnectorCatalogRepository connectorCatalogRepository) {
        this.orgConnectorRepository = orgConnectorRepository;
        this.connectorCatalogRepository = connectorCatalogRepository;
    }

    public ListOrgConnectorsResponse handle(ListOrgConnectorsQuery query) {
        List<OrgConnectorResponse> responses = orgConnectorRepository.findAllByOrgId(query.getOrgId())
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
        return new ListOrgConnectorsResponse(responses);
    }

    private OrgConnectorResponse toResponse(OrgConnector oc) {
        String displayName = connectorCatalogRepository.findById(oc.connectorId())
                .map(c -> c.displayName())
                .orElse(oc.crmSlug());
        return new OrgConnectorResponse(
                oc.id(), oc.orgId(), oc.tenantId(), oc.connectorId(), oc.crmSlug(),
                displayName, oc.connectionMode(), oc.status(), oc.enabledObjects(),
                oc.lastSyncedAt() != null ? oc.lastSyncedAt().toString() : null,
                oc.errorMessage(),
                oc.createdAt() != null ? oc.createdAt().toString() : null
        );
    }
}
