package com.foxit.fusion.adminportal.infrastructure.controller;

import com.foxit.fusion.adminportal.application.query.connector.ListConnectorsQuery;
import com.foxit.fusion.adminportal.application.query.connector.ListConnectorsQueryHandler;
import com.foxit.fusion.adminportal.application.query.connector.ListConnectorsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/connectors")
@Tag(name = "Connectors", description = "CRM connector catalog")
public class ConnectorCatalogController {

    private final ListConnectorsQueryHandler listConnectorsQueryHandler;

    public ConnectorCatalogController(ListConnectorsQueryHandler listConnectorsQueryHandler) {
        this.listConnectorsQueryHandler = listConnectorsQueryHandler;
    }

    @GetMapping
    @Operation(summary = "List all available CRM connectors from the catalog")
    public ResponseEntity<ListConnectorsResponse> listConnectors() {
        return ResponseEntity.ok(listConnectorsQueryHandler.handle(ListConnectorsQuery.create()));
    }
}
