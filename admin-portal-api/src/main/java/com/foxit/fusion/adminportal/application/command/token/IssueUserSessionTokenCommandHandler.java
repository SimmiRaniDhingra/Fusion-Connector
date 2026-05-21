package com.foxit.fusion.adminportal.application.command.token;

import com.foxit.fusion.adminportal.domain.model.ImsRole;
import com.foxit.fusion.adminportal.domain.model.RoleMap;
import com.foxit.fusion.adminportal.domain.port.RoleResolverPort;
import com.foxit.fusion.adminportal.domain.port.TokenIssuerPort;
import com.foxit.fusion.adminportal.domain.repository.RoleMapRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;

@Service
public class IssueUserSessionTokenCommandHandler {

    private final TokenIssuerPort tokenIssuerPort;
    private final RoleResolverPort roleResolverPort;
    private final RoleMapRepository roleMapRepository;

    public IssueUserSessionTokenCommandHandler(TokenIssuerPort tokenIssuerPort,
                                               RoleResolverPort roleResolverPort,
                                               RoleMapRepository roleMapRepository) {
        this.tokenIssuerPort = tokenIssuerPort;
        this.roleResolverPort = roleResolverPort;
        this.roleMapRepository = roleMapRepository;
    }

    public UserSessionTokenResponse handle(IssueUserSessionTokenCommand command) {
        RoleMap roleMap = roleMapRepository.findByTenantId(command.getTenantId())
                .orElse(new RoleMap(command.getTenantId(), Collections.emptyMap(), ImsRole.ORG_USER, false));

        ImsRole resolvedRole = roleResolverPort.resolveRole(command.getExternalRole(), roleMap);

        String sessionToken = tokenIssuerPort.issueUserSessionToken(
                command.getExternalUserId(), command.getOrgId(), command.getExternalRole());

        Instant expiresAt = Instant.now().plus(1, ChronoUnit.HOURS);
        return new UserSessionTokenResponse(
                command.getOrgId(), command.getExternalUserId(), resolvedRole, sessionToken, expiresAt);
    }
}
