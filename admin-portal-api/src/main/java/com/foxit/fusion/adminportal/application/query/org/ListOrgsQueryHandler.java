package com.foxit.fusion.adminportal.application.query.org;

import com.foxit.fusion.adminportal.domain.model.Org;
import com.foxit.fusion.adminportal.domain.repository.OrgRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ListOrgsQueryHandler {

    private final OrgRepository orgRepository;

    public ListOrgsQueryHandler(OrgRepository orgRepository) {
        this.orgRepository = orgRepository;
    }

    public ListOrgsResponse handle(ListOrgsQuery query) {
        List<OrgResponse> orgs = orgRepository.findAllByTenantId(query.getTenantId()).stream()
                .map(org -> new OrgResponse(org.id(), org.tenantId(), org.externalOrgId(), org.name(), org.status(), org.connectorCount(), org.createdAt()))
                .collect(Collectors.toList());
        return new ListOrgsResponse(orgs, null, false);
    }
}
