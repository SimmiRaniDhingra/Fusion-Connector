package com.foxit.fusion.adminportal.infrastructure.controller;

import com.foxit.fusion.adminportal.application.command.org.CreateOrgCommand;
import com.foxit.fusion.adminportal.application.command.org.CreateOrgCommandHandler;
import com.foxit.fusion.adminportal.application.command.org.CreateOrgResponse;
import com.foxit.fusion.adminportal.application.query.org.GetOrgQuery;
import com.foxit.fusion.adminportal.application.query.org.GetOrgQueryHandler;
import com.foxit.fusion.adminportal.application.query.org.ListOrgsQuery;
import com.foxit.fusion.adminportal.application.query.org.ListOrgsQueryHandler;
import com.foxit.fusion.adminportal.application.query.org.ListOrgsResponse;
import com.foxit.fusion.adminportal.application.query.org.OrgResponse;
import com.foxit.fusion.adminportal.infrastructure.controller.request.CreateOrgRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orgs")
@Tag(name = "Orgs", description = "Organisation management within a tenant")
public class OrgController {

    private final CreateOrgCommandHandler createOrgCommandHandler;
    private final GetOrgQueryHandler getOrgQueryHandler;
    private final ListOrgsQueryHandler listOrgsQueryHandler;

    public OrgController(CreateOrgCommandHandler createOrgCommandHandler,
                         GetOrgQueryHandler getOrgQueryHandler,
                         ListOrgsQueryHandler listOrgsQueryHandler) {
        this.createOrgCommandHandler = createOrgCommandHandler;
        this.getOrgQueryHandler = getOrgQueryHandler;
        this.listOrgsQueryHandler = listOrgsQueryHandler;
    }

    @PostMapping
    @Operation(summary = "Create a new org within a tenant")
    public ResponseEntity<CreateOrgResponse> createOrg(
            @RequestHeader("x-account-id") String tenantId,
            @Valid @RequestBody CreateOrgRequest request) {
        CreateOrgCommand command = CreateOrgCommand.builder()
                .tenantId(tenantId)
                .externalOrgId(request.externalOrgId())
                .name(request.name())
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(createOrgCommandHandler.handle(command));
    }

    @GetMapping
    @Operation(summary = "List all orgs for the authenticated tenant")
    public ResponseEntity<ListOrgsResponse> listOrgs(
            @RequestHeader("x-account-id") String tenantId) {
        return ResponseEntity.ok(listOrgsQueryHandler.handle(
                ListOrgsQuery.builder().tenantId(tenantId).build()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get org by ID")
    public ResponseEntity<OrgResponse> getOrg(@PathVariable String id) {
        return ResponseEntity.ok(getOrgQueryHandler.handle(
                GetOrgQuery.builder().orgId(id).build()));
    }
}
