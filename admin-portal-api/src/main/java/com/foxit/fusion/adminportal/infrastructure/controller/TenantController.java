package com.foxit.fusion.adminportal.infrastructure.controller;

import com.foxit.fusion.adminportal.application.command.tenant.*;
import com.foxit.fusion.adminportal.application.query.tenant.GetTenantQuery;
import com.foxit.fusion.adminportal.application.query.tenant.GetTenantQueryHandler;
import com.foxit.fusion.adminportal.application.query.tenant.TenantResponse;
import com.foxit.fusion.adminportal.infrastructure.controller.request.CreateTenantRequest;
import com.foxit.fusion.adminportal.infrastructure.controller.request.UpdateTenantRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tenants")
@Tag(name = "Tenants", description = "Tenant provisioning and management")
public class TenantController {

    private final CreateTenantCommandHandler createTenantCommandHandler;
    private final GetTenantQueryHandler getTenantQueryHandler;
    private final UpdateTenantCommandHandler updateTenantCommandHandler;
    private final RotateApiKeyCommandHandler rotateApiKeyCommandHandler;

    public TenantController(CreateTenantCommandHandler createTenantCommandHandler,
                            GetTenantQueryHandler getTenantQueryHandler,
                            UpdateTenantCommandHandler updateTenantCommandHandler,
                            RotateApiKeyCommandHandler rotateApiKeyCommandHandler) {
        this.createTenantCommandHandler = createTenantCommandHandler;
        this.getTenantQueryHandler = getTenantQueryHandler;
        this.updateTenantCommandHandler = updateTenantCommandHandler;
        this.rotateApiKeyCommandHandler = rotateApiKeyCommandHandler;
    }

    @PostMapping
    @Operation(summary = "Create a new tenant", description = "IMS platform team only. Returns the API key once — store it securely.")
    public ResponseEntity<CreateTenantResponse> createTenant(@Valid @RequestBody CreateTenantRequest request) {
        CreateTenantCommand command = CreateTenantCommand.builder()
                .name(request.name())
                .contactEmail(request.contactEmail())
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(createTenantCommandHandler.handle(command));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get tenant by ID")
    public ResponseEntity<TenantResponse> getTenant(@PathVariable String id) {
        return ResponseEntity.ok(getTenantQueryHandler.handle(GetTenantQuery.builder().tenantId(id).build()));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update tenant configuration (webhook URL, contact email, etc.)")
    public ResponseEntity<UpdateTenantResponse> updateTenant(
            @PathVariable String id,
            @Valid @RequestBody UpdateTenantRequest request) {
        UpdateTenantCommand command = UpdateTenantCommand.builder()
                .tenantId(id)
                .contactEmail(request.contactEmail())
                .webhookUrl(request.webhookUrl())
                .build();
        return ResponseEntity.ok(updateTenantCommandHandler.handle(command));
    }

    @PostMapping("/{id}/rotate-key")
    @Operation(summary = "Rotate the tenant API key — old key is immediately invalidated")
    public ResponseEntity<RotateApiKeyResponse> rotateApiKey(@PathVariable String id) {
        return ResponseEntity.ok(rotateApiKeyCommandHandler.handle(
                RotateApiKeyCommand.builder().tenantId(id).build()));
    }
}
