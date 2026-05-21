package com.foxit.fusion.adminportal.application.command.tenant;

import com.foxit.fusion.adminportal.domain.event.TenantCreatedEvent;
import com.foxit.fusion.adminportal.domain.model.Tenant;
import com.foxit.fusion.adminportal.domain.port.ApiKeyHashingPort;
import com.foxit.fusion.adminportal.domain.repository.TenantRepository;
import com.foxit.fusion.adminportal.infrastructure.entity.ApiKeyEntity;
import com.foxit.fusion.adminportal.infrastructure.repository.PostgresApiKeyRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class CreateTenantCommandHandler {

    private final TenantRepository tenantRepository;
    private final ApiKeyHashingPort apiKeyHashingPort;
    private final PostgresApiKeyRepository apiKeyRepository;
    private final ApplicationEventPublisher eventPublisher;

    public CreateTenantCommandHandler(TenantRepository tenantRepository,
                                      ApiKeyHashingPort apiKeyHashingPort,
                                      PostgresApiKeyRepository apiKeyRepository,
                                      ApplicationEventPublisher eventPublisher) {
        this.tenantRepository = tenantRepository;
        this.apiKeyHashingPort = apiKeyHashingPort;
        this.apiKeyRepository = apiKeyRepository;
        this.eventPublisher = eventPublisher;
    }

    public CreateTenantResponse handle(CreateTenantCommand command) {
        String id = UUID.randomUUID().toString();
        String rawKey = "ims_live_" + UUID.randomUUID().toString().replace("-", "");
        String hashedKey = apiKeyHashingPort.hash(rawKey);

        Tenant tenant = new Tenant(id, command.getName(), command.getContactEmail(), "ACTIVE", null, null, null);
        tenantRepository.save(tenant);

        // Persist the hashed API key
        ApiKeyEntity apiKeyEntity = new ApiKeyEntity();
        apiKeyEntity.setId(UUID.randomUUID().toString());
        apiKeyEntity.setTenantId(id);
        apiKeyEntity.setHash(hashedKey);
        apiKeyEntity.setPrefix(rawKey.substring(0, Math.min(16, rawKey.length())));
        apiKeyRepository.save(apiKeyEntity);

        eventPublisher.publishEvent(new TenantCreatedEvent(id, command.getName()));

        return new CreateTenantResponse(id, command.getName(), command.getContactEmail(), rawKey, Instant.now());
    }
}
