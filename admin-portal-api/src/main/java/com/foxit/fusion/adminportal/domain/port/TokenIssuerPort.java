package com.foxit.fusion.adminportal.domain.port;

public interface TokenIssuerPort {
    String issueOrgToken(String orgId, String tenantId);
    String issueUserSessionToken(String userId, String orgId, String externalRole);
}
