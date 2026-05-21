package com.foxit.fusion.adminportal.application.command.tenant;

import com.foxit.fusion.adminportal.application.exceptionhandler.TenantNotFoundException;
import com.foxit.fusion.adminportal.domain.model.Tenant;
import com.foxit.fusion.adminportal.domain.repository.TenantRepository;
import org.springframework.stereotype.Service;

@Service
public class UpdateTenantCommandHandler {

    private final TenantRepository tenantRepository;

    public UpdateTenantCommandHandler(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    public UpdateTenantResponse handle(UpdateTenantCommand command) {
        Tenant existing = tenantRepository.findById(command.getTenantId())
                .orElseThrow(() -> new TenantNotFoundException(command.getTenantId()));

        Tenant updated = new Tenant(
                existing.id(),
                existing.name(),
                command.getContactEmail() != null ? command.getContactEmail() : existing.contactEmail(),
                existing.status(),
                command.getWebhookUrl() != null ? command.getWebhookUrl() : existing.webhookUrl(),
                existing.createdAt(),
                existing.updatedAt()
        );

        Tenant saved = tenantRepository.save(updated);
        return new UpdateTenantResponse(saved.id(), saved.name(), saved.contactEmail(), saved.webhookUrl());
    }
}
