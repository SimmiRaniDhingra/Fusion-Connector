package com.foxit.fusion.adminportal.application.eventlistener;

import com.foxit.fusion.adminportal.domain.event.AdminRoleChangedEvent;
import com.foxit.fusion.adminportal.domain.model.AuditEntry;
import com.foxit.fusion.adminportal.domain.repository.AuditEntryRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class AuditWriterEventListener {

    private final AuditEntryRepository auditEntryRepository;

    public AuditWriterEventListener(AuditEntryRepository auditEntryRepository) {
        this.auditEntryRepository = auditEntryRepository;
    }

    @EventListener
    public void onAdminRoleChanged(AdminRoleChangedEvent event) {
        AuditEntry entry = new AuditEntry(
                UUID.randomUUID().toString(),
                event.tenantId(),
                event.adminUserId(),
                event.action(),
                event.adminUserId(),
                null,
                Instant.now()
        );
        auditEntryRepository.save(entry);
    }
}
