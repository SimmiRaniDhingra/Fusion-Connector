package com.foxit.fusion.adminportal.application.command.rolemap;

import com.foxit.fusion.adminportal.application.exceptionhandler.RoleEscalationException;
import com.foxit.fusion.adminportal.domain.model.ImsRole;
import com.foxit.fusion.adminportal.domain.model.OrgRoleOverride;
import com.foxit.fusion.adminportal.domain.repository.OrgRoleOverrideRepository;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class UpsertOrgRoleOverrideCommandHandler {

    private final OrgRoleOverrideRepository overrideRepository;

    public UpsertOrgRoleOverrideCommandHandler(OrgRoleOverrideRepository overrideRepository) {
        this.overrideRepository = overrideRepository;
    }

    public OrgRoleOverride handle(UpsertOrgRoleOverrideCommand command) {
        Map<String, ImsRole> converted = new HashMap<>();
        if (command.getMappings() != null) {
            for (Map.Entry<String, String> entry : command.getMappings().entrySet()) {
                ImsRole role = ImsRole.valueOf(entry.getValue());
                if (role == ImsRole.TENANT_OWNER || role == ImsRole.TENANT_ADMIN) {
                    throw new RoleEscalationException();
                }
                converted.put(entry.getKey(), role);
            }
        }

        // Reuse existing ID if override already exists; otherwise generate a new one
        Optional<OrgRoleOverride> existing = overrideRepository
                .findByTenantIdAndOrgId(command.getTenantId(), command.getOrgId());

        String id = existing.map(OrgRoleOverride::id).orElse(UUID.randomUUID().toString());

        OrgRoleOverride override = new OrgRoleOverride(
                id,
                command.getTenantId(),
                command.getOrgId(),
                converted
        );

        return overrideRepository.save(override);
    }
}
