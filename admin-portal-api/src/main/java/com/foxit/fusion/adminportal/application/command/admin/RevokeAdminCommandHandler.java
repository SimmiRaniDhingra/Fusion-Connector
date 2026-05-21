package com.foxit.fusion.adminportal.application.command.admin;

import com.foxit.fusion.adminportal.application.exceptionhandler.AdminNotFoundException;
import com.foxit.fusion.adminportal.domain.event.AdminRoleChangedEvent;
import com.foxit.fusion.adminportal.domain.model.AdminState;
import com.foxit.fusion.adminportal.domain.model.AdminUser;
import com.foxit.fusion.adminportal.domain.repository.AdminUserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
public class RevokeAdminCommandHandler {

    private final AdminUserRepository adminUserRepository;
    private final ApplicationEventPublisher eventPublisher;

    public RevokeAdminCommandHandler(AdminUserRepository adminUserRepository,
                                     ApplicationEventPublisher eventPublisher) {
        this.adminUserRepository = adminUserRepository;
        this.eventPublisher = eventPublisher;
    }

    public RevokeAdminResponse handle(RevokeAdminCommand command) {
        AdminUser existing = adminUserRepository.findById(command.getAdminUserId())
                .orElseThrow(() -> new AdminNotFoundException(command.getAdminUserId()));

        AdminUser updated = new AdminUser(
                existing.id(), existing.tenantId(), existing.orgId(),
                existing.email(), existing.externalUserId(),
                AdminState.REVOKED, existing.role()
        );

        AdminUser saved = adminUserRepository.save(updated);
        eventPublisher.publishEvent(new AdminRoleChangedEvent(saved.id(), saved.tenantId(), "REVOKE", saved.role()));

        return new RevokeAdminResponse(saved.id(), saved.state().name());
    }
}
