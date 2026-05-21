package com.foxit.fusion.adminportal.domain.port;

import com.foxit.fusion.adminportal.domain.model.AdminUser;

public interface AdminNotificationPort {
    void sendInviteEmail(AdminUser adminUser, String inviteToken);
}
