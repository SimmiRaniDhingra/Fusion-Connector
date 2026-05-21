package com.foxit.fusion.adminportal.application.command.tenant;

import com.foxit.fusion.adminportal.application.exceptionhandler.TenantNotFoundException;
import com.foxit.fusion.adminportal.domain.model.Tenant;
import com.foxit.fusion.adminportal.domain.port.ApiKeyHashingPort;
import com.foxit.fusion.adminportal.domain.repository.TenantRepository;
import com.foxit.fusion.adminportal.infrastructure.entity.ApiKeyEntity;
import com.foxit.fusion.adminportal.infrastructure.repository.PostgresApiKeyRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class RotateApiKeyCommandHandler {

    private final TenantRepository tenantRepository;
    private final ApiKeyHashingPort apiKeyHashingPort;
    private final PostgresApiKeyRepository apiKeyRepository;

    public RotateApiKeyCommandHandler(TenantRepository tenantRepository,
                                      ApiKeyHashingPort apiKeyHashingPort,
                                      PostgresApiKeyRepository apiKeyRepository) {
        this.tenantRepository = tenantRepository;
        this.apiKeyHashingPort = apiKeyHashingPort;
        this.apiKeyRepository = apiKeyRepository;
    }

    public RotateApiKeyResponse handle(RotateApiKeyCommand command) {
        Tenant existing = tenantRepository.findById(command.getTenantId())
                .orElseThrow(() -> new TenantNotFoundException(command.getTenantId()));

        String rawKey = "ims_live_" + UUID.randomUUID().toString().replace("-", "");
        String hashedKey = apiKeyHashingPort.hash(rawKey);

        // Revoke all existing active keys for this tenant
        apiKeyRepository.revokeAllForTenant(existing.id(), Instant.now());

        // Save the new hashed key
        ApiKeyEntity apiKeyEntity = new ApiKeyEntity();
        apiKeyEntity.setId(UUID.randomUUID().toString());
        apiKeyEntity.setTenantId(existing.id());
        apiKeyEntity.setHash(hashedKey);
        apiKeyEntity.setPrefix(rawKey.substring(0, Math.min(16, rawKey.length())));
        apiKeyEntity.setRotatedAt(Instant.now());
        apiKeyRepository.save(apiKeyEntity);

        tenantRepository.save(existing);

        return new RotateApiKeyResponse(existing.id(), rawKey);
    }
}
