package com.foxit.fusion.adminportal.application.query.tenant;

import com.foxit.fusion.adminportal.application.exceptionhandler.TenantNotFoundException;
import com.foxit.fusion.adminportal.domain.model.Tenant;
import com.foxit.fusion.adminportal.domain.repository.TenantRepository;
import org.springframework.stereotype.Service;

@Service
public class GetTenantQueryHandler {

    private final TenantRepository tenantRepository;

    public GetTenantQueryHandler(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    public TenantResponse handle(GetTenantQuery query) {
        Tenant tenant = tenantRepository.findById(query.getTenantId())
                .orElseThrow(() -> new TenantNotFoundException(query.getTenantId()));
        return new TenantResponse(tenant.id(), tenant.name(), tenant.contactEmail(), tenant.status(), tenant.webhookUrl(), tenant.createdAt(), tenant.updatedAt());
    }
}
