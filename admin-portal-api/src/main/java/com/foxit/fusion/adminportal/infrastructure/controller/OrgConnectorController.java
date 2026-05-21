package com.foxit.fusion.adminportal.infrastructure.controller;

import com.foxit.fusion.adminportal.application.command.orgconnector.*;
import com.foxit.fusion.adminportal.application.query.orgconnector.*;
import com.foxit.fusion.adminportal.domain.repository.OrgConnectorRepository;
import com.foxit.fusion.adminportal.infrastructure.controller.request.EnableConnectorRequest;
import com.foxit.fusion.adminportal.infrastructure.controller.request.UpdateConnectorStatusRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orgs/{orgId}/connectors")
@Tag(name = "Org Connectors", description = "Manage CRM connectors enabled for an organization")
public class OrgConnectorController {

    private final EnableConnectorCommandHandler enableConnectorCommandHandler;
    private final UpdateConnectorStatusCommandHandler updateConnectorStatusCommandHandler;
    private final ListOrgConnectorsQueryHandler listOrgConnectorsQueryHandler;
    private final OrgConnectorRepository orgConnectorRepository;

    public OrgConnectorController(EnableConnectorCommandHandler enableConnectorCommandHandler,
                                   UpdateConnectorStatusCommandHandler updateConnectorStatusCommandHandler,
                                   ListOrgConnectorsQueryHandler listOrgConnectorsQueryHandler,
                                   OrgConnectorRepository orgConnectorRepository) {
        this.enableConnectorCommandHandler = enableConnectorCommandHandler;
        this.updateConnectorStatusCommandHandler = updateConnectorStatusCommandHandler;
        this.listOrgConnectorsQueryHandler = listOrgConnectorsQueryHandler;
        this.orgConnectorRepository = orgConnectorRepository;
    }

    @GetMapping
    @Operation(summary = "List all connectors enabled for an org")
    public ResponseEntity<ListOrgConnectorsResponse> listOrgConnectors(
            @RequestHeader("x-account-id") String tenantId,
            @PathVariable String orgId) {
        return ResponseEntity.ok(listOrgConnectorsQueryHandler.handle(
                ListOrgConnectorsQuery.builder().orgId(orgId).build()));
    }

    @PostMapping
    @Operation(summary = "Enable a CRM connector for an org")
    public ResponseEntity<EnableConnectorResponse> enableConnector(
            @RequestHeader("x-account-id") String tenantId,
            @PathVariable String orgId,
            @Valid @RequestBody EnableConnectorRequest request) {
        EnableConnectorCommand command = EnableConnectorCommand.builder()
                .tenantId(tenantId)
                .orgId(orgId)
                .crmSlug(request.crmSlug())
                .connectionMode(request.connectionMode())
                .enabledObjects(request.enabledObjects())
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(enableConnectorCommandHandler.handle(command));
    }

    @PatchMapping("/{connectorId}")
    @Operation(summary = "Update connector status (ACTIVE, DISCONNECTED, ERROR, PENDING_AUTH)")
    public ResponseEntity<OrgConnectorResponse> updateConnectorStatus(
            @RequestHeader("x-account-id") String tenantId,
            @PathVariable String orgId,
            @PathVariable String connectorId,
            @RequestBody UpdateConnectorStatusRequest request) {
        UpdateConnectorStatusCommand command = UpdateConnectorStatusCommand.builder()
                .connectorId(connectorId)
                .status(request.status())
                .errorMessage(request.errorMessage())
                .build();
        return ResponseEntity.ok(updateConnectorStatusCommandHandler.handle(command));
    }

    @DeleteMapping("/{connectorId}")
    @Operation(summary = "Disable and remove a connector from an org")
    public ResponseEntity<Void> deleteConnector(
            @RequestHeader("x-account-id") String tenantId,
            @PathVariable String orgId,
            @PathVariable String connectorId) {
        orgConnectorRepository.deleteById(connectorId);
        return ResponseEntity.noContent().build();
    }
}
