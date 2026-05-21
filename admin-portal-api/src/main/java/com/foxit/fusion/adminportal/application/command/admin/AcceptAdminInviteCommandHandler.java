package com.foxit.fusion.adminportal.application.command.admin;

import com.foxit.fusion.adminportal.application.exceptionhandler.AdminNotFoundException;
import com.foxit.fusion.adminportal.domain.model.AdminState;
import com.foxit.fusion.adminportal.domain.model.AdminUser;
import com.foxit.fusion.adminportal.domain.repository.AdminUserRepository;
import org.springframework.stereotype.Service;

@Service
public class AcceptAdminInviteCommandHandler {

    private final AdminUserRepository adminUserRepository;

    public AcceptAdminInviteCommandHandler(AdminUserRepository adminUserRepository) {
        this.adminUserRepository = adminUserRepository;
    }

    public AcceptInviteResponse handle(AcceptAdminInviteCommand command) {
        AdminUser existing = adminUserRepository.findById(command.getAdminUserId())
                .orElseThrow(() -> new AdminNotFoundException(command.getAdminUserId()));

        AdminUser updated = new AdminUser(
                existing.id(), existing.tenantId(), existing.orgId(),
                existing.email(), existing.externalUserId(),
                AdminState.ACTIVE, existing.role()
        );

        AdminUser saved = adminUserRepository.save(updated);
        return new AcceptInviteResponse(saved.id(), saved.state().name());
    }
}
