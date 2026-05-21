package com.foxit.fusion.adminportal.application.query.rolemap;

import com.foxit.fusion.adminportal.domain.model.ImsRole;
import com.foxit.fusion.adminportal.domain.model.OrgRoleOverride;
import com.foxit.fusion.adminportal.domain.model.RoleMap;
import com.foxit.fusion.adminportal.domain.port.RoleResolverPort;
import com.foxit.fusion.adminportal.domain.repository.OrgRoleOverrideRepository;
import com.foxit.fusion.adminportal.domain.repository.RoleMapRepository;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Optional;

@Service
public class TestRoleMapQueryHandler {

    private final RoleMapRepository roleMapRepository;
    private final OrgRoleOverrideRepository overrideRepository;
    private final RoleResolverPort roleResolverPort;

    public TestRoleMapQueryHandler(RoleMapRepository roleMapRepository,
                                   OrgRoleOverrideRepository overrideRepository,
                                   RoleResolverPort roleResolverPort) {
        this.roleMapRepository = roleMapRepository;
        this.overrideRepository = overrideRepository;
        this.roleResolverPort = roleResolverPort;
    }

    public TestRoleMapResponse handle(TestRoleMapQuery query) {
        RoleMap globalRoleMap = roleMapRepository.findByTenantId(query.getTenantId())
                .orElse(new RoleMap(query.getTenantId(), Collections.emptyMap(), ImsRole.ORG_USER, false));

        // If orgId provided, check org-specific override first
        if (query.getOrgId() != null && !query.getOrgId().isBlank()) {
            Optional<OrgRoleOverride> override = overrideRepository
                    .findByTenantIdAndOrgId(query.getTenantId(), query.getOrgId());

            if (override.isPresent() && override.get().mappings().containsKey(query.getExternalRole())) {
                ImsRole resolvedRole = override.get().mappings().get(query.getExternalRole());
                return new TestRoleMapResponse(query.getExternalRole(), resolvedRole, "ORG_OVERRIDE");
            }
        }

        ImsRole resolvedRole = roleResolverPort.resolveRole(query.getExternalRole(), globalRoleMap);
        String source = globalRoleMap.mappings().containsKey(query.getExternalRole()) ? "GLOBAL_MAPPING" : "DEFAULT";

        return new TestRoleMapResponse(query.getExternalRole(), resolvedRole, source);
    }
}
