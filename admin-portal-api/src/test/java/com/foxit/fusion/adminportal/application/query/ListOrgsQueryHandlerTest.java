package com.foxit.fusion.adminportal.application.query;

import com.foxit.fusion.adminportal.application.query.org.ListOrgsQuery;
import com.foxit.fusion.adminportal.application.query.org.ListOrgsQueryHandler;
import com.foxit.fusion.adminportal.application.query.org.ListOrgsResponse;
import com.foxit.fusion.adminportal.application.query.org.OrgResponse;
import com.foxit.fusion.adminportal.domain.model.Org;
import com.foxit.fusion.adminportal.domain.repository.OrgRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ListOrgsQueryHandler")
class ListOrgsQueryHandlerTest {

    @Mock
    OrgRepository orgRepository;

    ListOrgsQueryHandler handler;

    @BeforeEach
    void setUp() {
        handler = new ListOrgsQueryHandler(orgRepository);
    }

    @Test
    @DisplayName("should return all orgs belonging to the given tenant")
    void shouldReturnOrgsForTenant() {
        String tenantId = "tenant-abc";
        List<Org> repoOrgs = List.of(
                new Org("org-1", tenantId, "ext-001", "Org One", "ACTIVE"),
                new Org("org-2", tenantId, "ext-002", "Org Two", "ACTIVE")
        );
        when(orgRepository.findAllByTenantId(tenantId)).thenReturn(repoOrgs);

        ListOrgsQuery query = ListOrgsQuery.builder().tenantId(tenantId).build();
        ListOrgsResponse response = handler.handle(query);

        assertThat(response.orgs()).hasSize(2);

        OrgResponse first = response.orgs().get(0);
        assertThat(first.orgId()).isEqualTo("org-1");
        assertThat(first.tenantId()).isEqualTo(tenantId);
        assertThat(first.externalOrgId()).isEqualTo("ext-001");
        assertThat(first.name()).isEqualTo("Org One");
        assertThat(first.status()).isEqualTo("ACTIVE");

        OrgResponse second = response.orgs().get(1);
        assertThat(second.orgId()).isEqualTo("org-2");
        assertThat(second.externalOrgId()).isEqualTo("ext-002");
    }

    @Test
    @DisplayName("should pass the tenantId filter to the repository")
    void shouldPassTenantIdFilterToRepository() {
        String tenantId = "tenant-xyz";
        when(orgRepository.findAllByTenantId(tenantId)).thenReturn(List.of());

        handler.handle(ListOrgsQuery.builder().tenantId(tenantId).build());

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(orgRepository).findAllByTenantId(captor.capture());
        assertThat(captor.getValue()).isEqualTo(tenantId);
    }

    @Test
    @DisplayName("should return an empty list when the tenant has no orgs")
    void shouldReturnEmptyListWhenNoOrgs() {
        String tenantId = "tenant-empty";
        when(orgRepository.findAllByTenantId(tenantId)).thenReturn(List.of());

        ListOrgsResponse response = handler.handle(
                ListOrgsQuery.builder().tenantId(tenantId).build());

        assertThat(response.orgs()).isEmpty();
    }

    @Test
    @DisplayName("should not call repository with a different tenantId than the one in the query")
    void shouldNeverCallRepositoryWithWrongTenantId() {
        String tenantId = "tenant-correct";
        when(orgRepository.findAllByTenantId(tenantId)).thenReturn(List.of());

        handler.handle(ListOrgsQuery.builder().tenantId(tenantId).build());

        verify(orgRepository, never()).findAllByTenantId("tenant-wrong");
    }
}
