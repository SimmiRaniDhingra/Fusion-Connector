package com.foxit.fusion.adminportal.infrastructure.controller;

import com.foxit.fusion.adminportal.application.command.admin.*;
import com.foxit.fusion.adminportal.infrastructure.controller.request.InviteAdminRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@Tag(name = "Admins", description = "Tenant and org admin invitation and lifecycle management")
public class AdminController {

    private final InviteTenantAdminCommandHandler inviteTenantAdminCommandHandler;
    private final AcceptAdminInviteCommandHandler acceptAdminInviteCommandHandler;
    private final RevokeAdminCommandHandler revokeAdminCommandHandler;
    private final SuspendAdminCommandHandler suspendAdminCommandHandler;
    private final ReinstateAdminCommandHandler reinstateAdminCommandHandler;

    public AdminController(InviteTenantAdminCommandHandler inviteTenantAdminCommandHandler,
                           AcceptAdminInviteCommandHandler acceptAdminInviteCommandHandler,
                           RevokeAdminCommandHandler revokeAdminCommandHandler,
                           SuspendAdminCommandHandler suspendAdminCommandHandler,
                           ReinstateAdminCommandHandler reinstateAdminCommandHandler) {
        this.inviteTenantAdminCommandHandler = inviteTenantAdminCommandHandler;
        this.acceptAdminInviteCommandHandler = acceptAdminInviteCommandHandler;
        this.revokeAdminCommandHandler = revokeAdminCommandHandler;
        this.suspendAdminCommandHandler = suspendAdminCommandHandler;
        this.reinstateAdminCommandHandler = reinstateAdminCommandHandler;
    }

    @PostMapping("/api/v1/tenants/{id}/admins")
    @Operation(summary = "Invite a new tenant admin", description = "Sends an invitation to the specified email address for the given tenant.")
    public ResponseEntity<InviteAdminResponse> inviteAdmin(
            @PathVariable String id,
            @RequestHeader(value = "x-actor-id", required = false) String actorId,
            @Valid @RequestBody InviteAdminRequest request) {
        InviteTenantAdminCommand command = InviteTenantAdminCommand.builder()
                .tenantId(id)
                .email(request.email())
                .invitedBy(actorId)
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(inviteTenantAdminCommandHandler.handle(command));
    }

    @PostMapping("/api/v1/admins/accept-invite")
    @Operation(summary = "Accept an admin invitation using an invite token")
    public ResponseEntity<AcceptInviteResponse> acceptInvite(@RequestBody Map<String, String> body) {
        AcceptAdminInviteCommand command = AcceptAdminInviteCommand.builder()
                .adminUserId(body.get("adminUserId"))
                .inviteToken(body.get("inviteToken"))
                .build();
        return ResponseEntity.ok(acceptAdminInviteCommandHandler.handle(command));
    }

    @DeleteMapping("/api/v1/admins/{id}/revoke")
    @Operation(summary = "Revoke an admin — immediately blocks access")
    public ResponseEntity<RevokeAdminResponse> revokeAdmin(
            @PathVariable String id,
            @RequestHeader(value = "x-actor-id", required = false) String actorId) {
        RevokeAdminCommand command = RevokeAdminCommand.builder()
                .adminUserId(id)
                .actorUserId(actorId)
                .build();
        return ResponseEntity.ok(revokeAdminCommandHandler.handle(command));
    }

    @PatchMapping("/api/v1/admins/{id}/suspend")
    @Operation(summary = "Suspend an admin — temporarily disables access")
    public ResponseEntity<SuspendAdminResponse> suspendAdmin(
            @PathVariable String id,
            @RequestHeader(value = "x-actor-id", required = false) String actorId) {
        SuspendAdminCommand command = SuspendAdminCommand.builder()
                .adminUserId(id)
                .actorUserId(actorId)
                .build();
        return ResponseEntity.ok(suspendAdminCommandHandler.handle(command));
    }

    @PatchMapping("/api/v1/admins/{id}/reinstate")
    @Operation(summary = "Reinstate a previously suspended admin")
    public ResponseEntity<ReinstateAdminResponse> reinstateAdmin(
            @PathVariable String id,
            @RequestHeader(value = "x-actor-id", required = false) String actorId) {
        ReinstateAdminCommand command = ReinstateAdminCommand.builder()
                .adminUserId(id)
                .actorUserId(actorId)
                .build();
        return ResponseEntity.ok(reinstateAdminCommandHandler.handle(command));
    }
}
