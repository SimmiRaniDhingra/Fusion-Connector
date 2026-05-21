package com.foxit.fusion.adminportal.application.query.rolemap;

import com.foxit.fusion.adminportal.domain.model.ImsRole;

public record TestRoleMapResponse(String externalRole, ImsRole resolvedRole, String source) {}
