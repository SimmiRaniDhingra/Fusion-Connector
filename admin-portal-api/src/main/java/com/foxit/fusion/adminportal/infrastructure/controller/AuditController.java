package com.foxit.fusion.adminportal.infrastructure.controller;

import com.foxit.fusion.adminportal.application.query.audit.ListAuditEntriesQuery;
import com.foxit.fusion.adminportal.application.query.audit.ListAuditEntriesQueryHandler;
import com.foxit.fusion.adminportal.application.query.audit.ListAuditEntriesResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuditController {

    private final ListAuditEntriesQueryHandler listAuditEntriesQueryHandler;

    public AuditController(ListAuditEntriesQueryHandler listAuditEntriesQueryHandler) {
        this.listAuditEntriesQueryHandler = listAuditEntriesQueryHandler;
    }

    @GetMapping("/api/v1/tenants/{id}/audit")
    public ResponseEntity<ListAuditEntriesResponse> listTenantAudit(@PathVariable String id) {
        ListAuditEntriesQuery query = ListAuditEntriesQuery.builder()
                .tenantId(id)
                .build();
        ListAuditEntriesResponse response = listAuditEntriesQueryHandler.handle(query);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/api/v1/orgs/{id}/audit")
    public ResponseEntity<ListAuditEntriesResponse> listOrgAudit(
            @PathVariable String id,
            @RequestHeader(value = "x-account-id", required = false) String tenantId) {
        ListAuditEntriesQuery query = ListAuditEntriesQuery.builder()
                .tenantId(tenantId)
                .orgId(id)
                .build();
        ListAuditEntriesResponse response = listAuditEntriesQueryHandler.handle(query);
        return ResponseEntity.ok(response);
    }
}
