package com.foxit.fusion.adminportal.infrastructure.controller;

import com.foxit.fusion.adminportal.application.command.token.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/tokens")
public class TokenController {

    private final IssueOrgTokenCommandHandler issueOrgTokenCommandHandler;
    private final IssueUserSessionTokenCommandHandler issueUserSessionTokenCommandHandler;

    public TokenController(IssueOrgTokenCommandHandler issueOrgTokenCommandHandler,
                           IssueUserSessionTokenCommandHandler issueUserSessionTokenCommandHandler) {
        this.issueOrgTokenCommandHandler = issueOrgTokenCommandHandler;
        this.issueUserSessionTokenCommandHandler = issueUserSessionTokenCommandHandler;
    }

    @PostMapping("/org-token")
    public ResponseEntity<OrgTokenResponse> issueOrgToken(
            @RequestHeader("x-account-id") String tenantId,
            @RequestBody Map<String, String> body) {
        IssueOrgTokenCommand command = IssueOrgTokenCommand.builder()
                .orgId(body.get("orgId"))
                .tenantId(tenantId)
                .build();
        OrgTokenResponse response = issueOrgTokenCommandHandler.handle(command);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/user-session")
    public ResponseEntity<UserSessionTokenResponse> issueUserSessionToken(
            @RequestHeader("x-account-id") String tenantId,
            @RequestHeader(value = "x-organization-id", required = false) String orgIdHeader,
            @RequestBody Map<String, String> body) {
        String orgId = orgIdHeader != null ? orgIdHeader : body.get("orgId");
        IssueUserSessionTokenCommand command = IssueUserSessionTokenCommand.builder()
                .orgId(orgId)
                .externalUserId(body.get("externalUserId"))
                .externalRole(body.get("externalRole"))
                .tenantId(tenantId)
                .build();
        UserSessionTokenResponse response = issueUserSessionTokenCommandHandler.handle(command);
        return ResponseEntity.ok(response);
    }
}
