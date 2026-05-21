package com.foxit.fusion.adminportal.application.query.connector;

import com.foxit.fusion.adminportal.domain.model.ConnectorCatalog;
import com.foxit.fusion.adminportal.domain.repository.ConnectorCatalogRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ListConnectorsQueryHandler {

    private final ConnectorCatalogRepository connectorCatalogRepository;

    public ListConnectorsQueryHandler(ConnectorCatalogRepository connectorCatalogRepository) {
        this.connectorCatalogRepository = connectorCatalogRepository;
    }

    public ListConnectorsResponse handle(ListConnectorsQuery query) {
        List<ConnectorCatalogResponse> responses = connectorCatalogRepository.findAllActive()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
        return new ListConnectorsResponse(responses);
    }

    private ConnectorCatalogResponse toResponse(ConnectorCatalog c) {
        return new ConnectorCatalogResponse(
                c.id(), c.crmSlug(), c.displayName(), c.tier(),
                c.authType(), c.enabledObjects(), c.logoUrl(), c.isActive()
        );
    }
}
