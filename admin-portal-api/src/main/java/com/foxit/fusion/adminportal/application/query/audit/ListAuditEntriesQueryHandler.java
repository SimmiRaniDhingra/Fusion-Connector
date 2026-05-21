package com.foxit.fusion.adminportal.application.query.audit;

import com.foxit.fusion.adminportal.domain.model.AuditEntry;
import com.foxit.fusion.adminportal.domain.repository.AuditEntryRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ListAuditEntriesQueryHandler {

    private final AuditEntryRepository auditEntryRepository;

    public ListAuditEntriesQueryHandler(AuditEntryRepository auditEntryRepository) {
        this.auditEntryRepository = auditEntryRepository;
    }

    public ListAuditEntriesResponse handle(ListAuditEntriesQuery query) {
        List<AuditEntry> entries = query.getOrgId() != null
                ? auditEntryRepository.findAllByOrgId(query.getOrgId())
                : auditEntryRepository.findAllByTenantId(query.getTenantId());

        List<AuditEntryResponse> responses = entries.stream()
                .map(e -> new AuditEntryResponse(
                        e.id(), e.tenantId(), e.actorUserId(), e.action(),
                        e.targetUserId(), e.orgId(),
                        e.createdAt() != null ? e.createdAt().toString() : null))
                .collect(Collectors.toList());

        return new ListAuditEntriesResponse(responses, null, false);
    }
}
