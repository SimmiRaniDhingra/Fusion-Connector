package com.foxit.fusion.adminportal.application.command.admin;

import com.foxit.fusion.adminportal.domain.event.AdminInvitedEvent;
import com.foxit.fusion.adminportal.domain.model.AdminState;
import com.foxit.fusion.adminportal.domain.model.AdminUser;
import com.foxit.fusion.adminportal.domain.model.ImsRole;
import com.foxit.fusion.adminportal.domain.repository.AdminUserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class InviteTenantAdminCommandHandler {

    private final AdminUserRepository adminUserRepository;
    private final ApplicationEventPublisher eventPublisher;

    public InviteTenantAdminCommandHandler(AdminUserRepository adminUserRepository,
                                           ApplicationEventPublisher eventPublisher) {
        this.adminUserRepository = adminUserRepository;
        this.eventPublisher = eventPublisher;
    }

    public InviteAdminResponse handle(InviteTenantAdminCommand command) {
        String id = UUID.randomUUID().toString();
        String inviteToken = UUID.randomUUID().toString();

        AdminUser adminUser = new AdminUser(
                id,
                command.getTenantId(),
                null,
                command.getEmail(),
                null,
                AdminState.PENDING,
                ImsRole.TENANT_ADMIN
        );

        AdminUser saved = adminUserRepository.save(adminUser);
        eventPublisher.publishEvent(new AdminInvitedEvent(id, command.getTenantId(), command.getEmail(), inviteToken));

        return new InviteAdminResponse(saved.id(), saved.email(), saved.state().name());
    }
}
