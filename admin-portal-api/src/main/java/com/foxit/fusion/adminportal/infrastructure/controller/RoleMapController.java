package com.foxit.fusion.adminportal.infrastructure.controller;

import com.foxit.fusion.adminportal.application.command.rolemap.*;
import com.foxit.fusion.adminportal.application.query.rolemap.*;
import com.foxit.fusion.adminportal.domain.model.OrgRoleOverride;
import com.foxit.fusion.adminportal.domain.repository.OrgRoleOverrideRepository;
import com.foxit.fusion.adminportal.infrastructure.controller.request.UpdateRoleMapRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/tenants/{id}/role-map")
@Tag(name = "Role Maps", description = "Manage external-to-IMS role mappings for a tenant")
public class RoleMapController {

    private final GetRoleMapQueryHandler getRoleMapQueryHandler;
    private final UpdateRoleMapCommandHandler updateRoleMapCommandHandler;
    private final TestRoleMapQueryHandler testRoleMapQueryHandler;
    private final UpsertOrgRoleOverrideCommandHandler upsertOverrideHandler;
    private final OrgRoleOverrideRepository overrideRepository;

    public RoleMapController(GetRoleMapQueryHandler getRoleMapQueryHandler,
                             UpdateRoleMapCommandHandler updateRoleMapCommandHandler,
                             TestRoleMapQueryHandler testRoleMapQueryHandler,
                             UpsertOrgRoleOverrideCommandHandler upsertOverrideHandler,
                             OrgRoleOverrideRepository overrideRepository) {
        this.getRoleMapQueryHandler = getRoleMapQueryHandler;
        this.updateRoleMapCommandHandler = updateRoleMapCommandHandler;
        this.testRoleMapQueryHandler = testRoleMapQueryHandler;
        this.upsertOverrideHandler = upsertOverrideHandler;
        this.overrideRepository = overrideRepository;
    }

    @GetMapping
    @Operation(summary = "Get the current role map for a tenant")
    public ResponseEntity<RoleMapResponse> getRoleMap(@PathVariable String id) {
        return ResponseEntity.ok(getRoleMapQueryHandler.handle(
                GetRoleMapQuery.builder().tenantId(id).build()));
    }

    @PutMapping
    @Operation(summary = "Replace the role map for a tenant")
    public ResponseEntity<UpdateRoleMapResponse> updateRoleMap(
            @PathVariable String id,
            @Valid @RequestBody UpdateRoleMapRequest request) {
        Map<String, String> mappings = request.mappings() == null
                ? Collections.emptyMap()
                : request.mappings().stream()
                        .collect(Collectors.toMap(
                                UpdateRoleMapRequest.RoleMappingEntry::externalRole,
                                UpdateRoleMapRequest.RoleMappingEntry::imsRole));

        boolean allowSelfAssign = request.allowOrgAdminSelfAssign() != null
                && request.allowOrgAdminSelfAssign();

        UpdateRoleMapCommand command = UpdateRoleMapCommand.builder()
                .tenantId(id)
                .mappings(mappings)
                .defaultRole(request.defaultRole())
                .allowOrgAdminSelfAssign(allowSelfAssign)
                .build();
        return ResponseEntity.ok(updateRoleMapCommandHandler.handle(command));
    }

    @PostMapping("/test")
    @Operation(summary = "Test how an external role maps to an IMS role (optional: pass orgId to test with override)")
    public ResponseEntity<TestRoleMapResponse> testRoleMap(
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        TestRoleMapQuery query = TestRoleMapQuery.builder()
                .tenantId(id)
                .externalRole(body.get("externalRole"))
                .orgId(body.get("orgId")) // optional
                .build();
        return ResponseEntity.ok(testRoleMapQueryHandler.handle(query));
    }

    // ── Per-Org Override endpoints ────────────────────────────────────────────

    @GetMapping("/overrides")
    @Operation(summary = "List all per-org role overrides for a tenant")
    public ResponseEntity<OrgRoleOverrideResponse.ListResponse> listOverrides(@PathVariable String id) {
        List<OrgRoleOverrideResponse> list = overrideRepository.findAllByTenantId(id).stream()
                .map(o -> new OrgRoleOverrideResponse(o.orgId(), o.mappings()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(new OrgRoleOverrideResponse.ListResponse(list));
    }

    @PutMapping("/overrides/{orgId}")
    @Operation(summary = "Create or replace the role override for a specific org")
    public ResponseEntity<OrgRoleOverrideResponse> upsertOverride(
            @PathVariable String id,
            @PathVariable String orgId,
            @RequestBody Map<String, String> mappings) {
        OrgRoleOverride saved = upsertOverrideHandler.handle(
                new UpsertOrgRoleOverrideCommand(id, orgId, mappings));
        return ResponseEntity.ok(new OrgRoleOverrideResponse(saved.orgId(), saved.mappings()));
    }

    @DeleteMapping("/overrides/{orgId}")
    @Operation(summary = "Remove the role override for a specific org")
    public ResponseEntity<Void> deleteOverride(
            @PathVariable String id,
            @PathVariable String orgId) {
        overrideRepository.deleteByTenantIdAndOrgId(id, orgId);
        return ResponseEntity.noContent().build();
    }
}
