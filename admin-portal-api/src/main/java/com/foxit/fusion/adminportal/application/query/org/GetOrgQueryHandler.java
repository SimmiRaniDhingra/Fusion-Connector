package com.foxit.fusion.adminportal.application.query.org;

import com.foxit.fusion.adminportal.application.exceptionhandler.OrgNotFoundException;
import com.foxit.fusion.adminportal.domain.model.Org;
import com.foxit.fusion.adminportal.domain.repository.OrgRepository;
import org.springframework.stereotype.Service;

@Service
public class GetOrgQueryHandler {

    private final OrgRepository orgRepository;

    public GetOrgQueryHandler(OrgRepository orgRepository) {
        this.orgRepository = orgRepository;
    }

    public OrgResponse handle(GetOrgQuery query) {
        Org org = orgRepository.findById(query.getOrgId())
                .orElseThrow(() -> new OrgNotFoundException(query.getOrgId()));
        return new OrgResponse(org.id(), org.tenantId(), org.externalOrgId(), org.name(), org.status(), org.connectorCount(), org.createdAt());
    }
}
