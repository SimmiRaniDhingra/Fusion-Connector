package com.foxit.fusion.adminportal.infrastructure.controller;

import com.foxit.fusion.adminportal.domain.port.ApiKeyHashingPort;
import com.foxit.fusion.adminportal.infrastructure.entity.ApiKeyEntity;
import com.foxit.fusion.adminportal.infrastructure.repository.PostgresApiKeyRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Auth", description = "API key validation for admin portal login")
public class AuthController {

    private final PostgresApiKeyRepository apiKeyRepository;
    private final ApiKeyHashingPort apiKeyHashingPort;

    public AuthController(PostgresApiKeyRepository apiKeyRepository,
                          ApiKeyHashingPort apiKeyHashingPort) {
        this.apiKeyRepository = apiKeyRepository;
        this.apiKeyHashingPort = apiKeyHashingPort;
    }

    public record ValidateRequest(
            @NotBlank String tenantId,
            @NotBlank String apiKey
    ) {}

    @PostMapping("/validate")
    @Operation(summary = "Validate an API key for a tenant — used by admin portal login")
    public ResponseEntity<Map<String, Object>> validate(@Valid @RequestBody ValidateRequest request) {
        String prefix = request.apiKey().substring(0, Math.min(16, request.apiKey().length()));

        List<ApiKeyEntity> candidates = apiKeyRepository.findActiveByTenantIdAndPrefix(
                request.tenantId(), prefix);

        for (ApiKeyEntity candidate : candidates) {
            if (apiKeyHashingPort.verify(request.apiKey(), candidate.getHash())) {
                // Update last_used_at
                apiKeyRepository.updateLastUsedAt(candidate.getId(), Instant.now());
                return ResponseEntity.ok(Map.of(
                        "valid", true,
                        "tenantId", request.tenantId()
                ));
            }
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("valid", false, "message", "Invalid API key or tenant ID"));
    }
}
