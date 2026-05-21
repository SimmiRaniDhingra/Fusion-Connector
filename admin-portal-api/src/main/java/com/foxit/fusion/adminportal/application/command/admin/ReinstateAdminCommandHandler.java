package com.foxit.fusion.adminportal.application.command.admin;

import com.foxit.fusion.adminportal.application.exceptionhandler.AdminNotFoundException;
import com.foxit.fusion.adminportal.domain.event.AdminRoleChangedEvent;
import com.foxit.fusion.adminportal.domain.model.AdminState;
import com.foxit.fusion.adminportal.domain.model.AdminUser;
import com.foxit.fusion.adminportal.domain.repository.AdminUserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
public class ReinstateAdminCommandHandler {

    private final AdminUserRepository adminUserRepository;
    private final ApplicationEventPublisher eventPublisher;

    public ReinstateAdminCommandHandler(AdminUserRepository adminUserRepository,
                                        ApplicationEventPublisher eventPublisher) {
        this.adminUserRepository = adminUserRepository;
        this.eventPublisher = eventPublisher;
    }

    public ReinstateAdminResponse handle(ReinstateAdminCommand command) {
        AdminUser existing = adminUserRepository.findById(command.getAdminUserId())
                .orElseThrow(() -> new AdminNotFoundException(command.getAdminUserId()));

        AdminUser updated = new AdminUser(
                existing.id(), existing.tenantId(), existing.orgId(),
                existing.email(), existing.externalUserId(),
                AdminState.ACTIVE, existing.role()
        );

        AdminUser saved = adminUserRepository.save(updated);
        eventPublisher.publishEvent(new AdminRoleChangedEvent(saved.id(), saved.tenantId(), "REINSTATE", saved.role()));

        return new ReinstateAdminResponse(saved.id(), saved.state().name());
    }
}
