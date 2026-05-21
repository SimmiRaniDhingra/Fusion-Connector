package com.foxit.fusion.adminportal.application.command;

import com.foxit.fusion.adminportal.application.command.tenant.CreateTenantCommand;
import com.foxit.fusion.adminportal.application.command.tenant.CreateTenantCommandHandler;
import com.foxit.fusion.adminportal.application.command.tenant.CreateTenantResponse;
import com.foxit.fusion.adminportal.domain.model.Tenant;
import com.foxit.fusion.adminportal.domain.port.ApiKeyHashingPort;
import com.foxit.fusion.adminportal.domain.repository.TenantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CreateTenantCommandHandler")
class CreateTenantCommandHandlerTest {

    @Mock TenantRepository tenantRepository;
    @Mock ApiKeyHashingPort apiKeyHashingPort;
    @Mock ApplicationEventPublisher eventPublisher;

    CreateTenantCommandHandler handler;

    @BeforeEach
    void setUp() {
        when(apiKeyHashingPort.hash(anyString())).thenReturn("hashed_key");
        handler = new CreateTenantCommandHandler(tenantRepository, apiKeyHashingPort, eventPublisher);
    }

    @Test
    @DisplayName("should create tenant, generate API key prefix starting with ims_live_, and publish event")
    void shouldCreateTenantAndGenerateApiKey() {
        CreateTenantCommand command = CreateTenantCommand.builder()
                .name("Foxit")
                .contactEmail("integrations@foxit.com")
                .build();

        CreateTenantResponse response = handler.handle(command);

        assertThat(response.name()).isEqualTo("Foxit");
        assertThat(response.contactEmail()).isEqualTo("integrations@foxit.com");
        assertThat(response.imsApiKey()).startsWith("ims_live_");
        assertThat(response.tenantId()).isNotBlank();

        ArgumentCaptor<Tenant> tenantCaptor = ArgumentCaptor.forClass(Tenant.class);
        verify(tenantRepository).save(tenantCaptor.capture());
        assertThat(tenantCaptor.getValue().status()).isEqualTo("ACTIVE");

        verify(eventPublisher).publishEvent(any());
        verify(apiKeyHashingPort).hash(anyString());
    }

    @Test
    @DisplayName("should assign unique tenant ID on each call")
    void shouldAssignUniqueTenantIds() {
        CreateTenantCommand command = CreateTenantCommand.builder()
                .name("Foxit")
                .contactEmail("integrations@foxit.com")
                .build();

        CreateTenantResponse r1 = handler.handle(command);
        CreateTenantResponse r2 = handler.handle(command);

        assertThat(r1.tenantId()).isNotEqualTo(r2.tenantId());
    }
}
