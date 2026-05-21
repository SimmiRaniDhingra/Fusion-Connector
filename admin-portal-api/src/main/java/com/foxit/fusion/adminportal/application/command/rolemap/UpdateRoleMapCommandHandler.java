package com.foxit.fusion.adminportal.application.command.rolemap;

import com.foxit.fusion.adminportal.application.exceptionhandler.RoleEscalationException;
import com.foxit.fusion.adminportal.domain.event.RoleMapUpdatedEvent;
import com.foxit.fusion.adminportal.domain.model.ImsRole;
import com.foxit.fusion.adminportal.domain.model.RoleMap;
import com.foxit.fusion.adminportal.domain.repository.RoleMapRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class UpdateRoleMapCommandHandler {

    private final RoleMapRepository roleMapRepository;
    private final ApplicationEventPublisher eventPublisher;

    public UpdateRoleMapCommandHandler(RoleMapRepository roleMapRepository,
                                       ApplicationEventPublisher eventPublisher) {
        this.roleMapRepository = roleMapRepository;
        this.eventPublisher = eventPublisher;
    }

    public UpdateRoleMapResponse handle(UpdateRoleMapCommand command) {
        Map<String, ImsRole> converted = new HashMap<>();
        if (command.getMappings() != null) {
            for (Map.Entry<String, String> entry : command.getMappings().entrySet()) {
                ImsRole role = ImsRole.valueOf(entry.getValue());
                if (role == ImsRole.TENANT_OWNER) {
                    throw new RoleEscalationException();
                }
                converted.put(entry.getKey(), role);
            }
        }

        ImsRole defaultRole = command.getDefaultRole() != null
                ? ImsRole.valueOf(command.getDefaultRole())
                : ImsRole.ORG_USER;

        RoleMap roleMap = new RoleMap(
                command.getTenantId(),
                converted,
                defaultRole,
                command.isAllowOrgAdminSelfAssign()
        );

        RoleMap saved = roleMapRepository.save(roleMap);
        eventPublisher.publishEvent(new RoleMapUpdatedEvent(command.getTenantId()));

        return new UpdateRoleMapResponse(saved.tenantId(), saved.mappings(), saved.defaultRole());
    }
}
