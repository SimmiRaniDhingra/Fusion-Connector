package com.foxit.fusion.adminportal.infrastructure.adapter;

import com.foxit.fusion.adminportal.domain.model.AdminUser;
import com.foxit.fusion.adminportal.domain.port.AdminNotificationPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class SmtpAdminNotificationAdapter implements AdminNotificationPort {

    private static final Logger log = LoggerFactory.getLogger(SmtpAdminNotificationAdapter.class);

    @Override
    public void sendInviteEmail(AdminUser adminUser, String inviteToken) {
        log.info("Sending invite to {} with token {}", adminUser.email(), inviteToken);
    }
}
