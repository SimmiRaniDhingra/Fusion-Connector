package com.foxit.fusion.adminportal.application.eventlistener;

import com.foxit.fusion.adminportal.domain.event.AdminInvitedEvent;
import com.foxit.fusion.adminportal.domain.model.AdminState;
import com.foxit.fusion.adminportal.domain.model.AdminUser;
import com.foxit.fusion.adminportal.domain.model.ImsRole;
import com.foxit.fusion.adminportal.domain.port.AdminNotificationPort;
import com.foxit.fusion.adminportal.domain.repository.AdminUserRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class AdminInviteEventListener {

    private final AdminNotificationPort adminNotificationPort;
    private final AdminUserRepository adminUserRepository;

    public AdminInviteEventListener(AdminNotificationPort adminNotificationPort,
                                    AdminUserRepository adminUserRepository) {
        this.adminNotificationPort = adminNotificationPort;
        this.adminUserRepository = adminUserRepository;
    }

    @EventListener
    public void onAdminInvited(AdminInvitedEvent event) {
        AdminUser adminUser = adminUserRepository.findById(event.adminUserId())
                .orElse(new AdminUser(event.adminUserId(), event.tenantId(), null,
                        event.email(), null, AdminState.PENDING, ImsRole.TENANT_ADMIN));
        adminNotificationPort.sendInviteEmail(adminUser, event.inviteToken());
    }
}
