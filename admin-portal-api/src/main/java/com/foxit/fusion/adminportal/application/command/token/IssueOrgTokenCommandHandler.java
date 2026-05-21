package com.foxit.fusion.adminportal.application.command.token;

import com.foxit.fusion.adminportal.domain.port.TokenIssuerPort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class IssueOrgTokenCommandHandler {

    private final TokenIssuerPort tokenIssuerPort;

    public IssueOrgTokenCommandHandler(TokenIssuerPort tokenIssuerPort) {
        this.tokenIssuerPort = tokenIssuerPort;
    }

    public OrgTokenResponse handle(IssueOrgTokenCommand command) {
        String token = tokenIssuerPort.issueOrgToken(command.getOrgId(), command.getTenantId());
        Instant expiresAt = Instant.now().plus(24, ChronoUnit.HOURS);
        return new OrgTokenResponse(command.getOrgId(), token, expiresAt);
    }
}
