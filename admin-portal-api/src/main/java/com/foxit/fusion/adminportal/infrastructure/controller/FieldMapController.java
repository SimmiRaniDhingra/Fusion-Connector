package com.foxit.fusion.adminportal.infrastructure.controller;

import com.foxit.fusion.adminportal.application.command.fieldmap.SaveFieldMapCommand;
import com.foxit.fusion.adminportal.application.command.fieldmap.SaveFieldMapCommandHandler;
import com.foxit.fusion.adminportal.application.command.fieldmap.SaveFieldMapResponse;
import com.foxit.fusion.adminportal.application.query.fieldmap.*;
import com.foxit.fusion.adminportal.infrastructure.controller.request.SaveFieldMapRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orgs/{orgId}/connectors/{connectorId}/field-map")
@Tag(name = "Field Maps", description = "Manage CRM field-to-document placeholder mappings")
public class FieldMapController {

    private final GetFieldMapQueryHandler getFieldMapQueryHandler;
    private final SaveFieldMapCommandHandler saveFieldMapCommandHandler;

    public FieldMapController(GetFieldMapQueryHandler getFieldMapQueryHandler,
                               SaveFieldMapCommandHandler saveFieldMapCommandHandler) {
        this.getFieldMapQueryHandler = getFieldMapQueryHandler;
        this.saveFieldMapCommandHandler = saveFieldMapCommandHandler;
    }

    @GetMapping
    @Operation(summary = "Get current field map for an org connector (auto-provisions if first access)")
    public ResponseEntity<FieldMapResponse> getFieldMap(
            @RequestHeader("x-account-id") String tenantId,
            @PathVariable String orgId,
            @PathVariable String connectorId) {
        try {
            return ResponseEntity.ok(getFieldMapQueryHandler.handle(
                    GetFieldMapQuery.builder().orgId(orgId).connectorId(connectorId).build()));
        } catch (com.foxit.fusion.adminportal.application.exceptionhandler.FieldMapNotFoundException e) {
            // Return empty field map structure if not yet configured
            return ResponseEntity.ok(new FieldMapResponse(null, orgId, connectorId, 0, List.of(), null));
        }
    }

    @PutMapping
    @Operation(summary = "Save field map entries — creates a new immutable version snapshot")
    public ResponseEntity<SaveFieldMapResponse> saveFieldMap(
            @RequestHeader("x-account-id") String tenantId,
            @PathVariable String orgId,
            @PathVariable String connectorId,
            @Valid @RequestBody SaveFieldMapRequest request) {
        SaveFieldMapCommand command = SaveFieldMapCommand.builder()
                .tenantId(tenantId)
                .orgId(orgId)
                .connectorId(connectorId)
                .entries(request.entries())
                .changeNote(request.changeNote())
                .createdBy(request.createdBy())
                .build();
        return ResponseEntity.ok(saveFieldMapCommandHandler.handle(command));
    }

    @GetMapping("/versions")
    @Operation(summary = "List all field map version history (newest first)")
    public ResponseEntity<List<FieldMapVersionResponse>> listVersions(
            @RequestHeader("x-account-id") String tenantId,
            @PathVariable String orgId,
            @PathVariable String connectorId) {
        return ResponseEntity.ok(getFieldMapQueryHandler.handleVersions(orgId, connectorId));
    }
}
