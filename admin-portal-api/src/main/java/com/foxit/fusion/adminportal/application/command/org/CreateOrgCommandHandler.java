package com.foxit.fusion.adminportal.application.command.org;

import com.foxit.fusion.adminportal.application.exceptionhandler.DuplicateOrgException;
import com.foxit.fusion.adminportal.domain.event.OrgCreatedEvent;
import com.foxit.fusion.adminportal.domain.model.Org;
import com.foxit.fusion.adminportal.domain.repository.OrgRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CreateOrgCommandHandler {

    private final OrgRepository orgRepository;
    private final ApplicationEventPublisher eventPublisher;

    public CreateOrgCommandHandler(OrgRepository orgRepository,
                                   ApplicationEventPublisher eventPublisher) {
        this.orgRepository = orgRepository;
        this.eventPublisher = eventPublisher;
    }

    public CreateOrgResponse handle(CreateOrgCommand command) {
        boolean duplicate = orgRepository.findAllByTenantId(command.getTenantId()).stream()
                .anyMatch(o -> o.externalOrgId().equals(command.getExternalOrgId()));
        if (duplicate) {
            throw new DuplicateOrgException(command.getExternalOrgId());
        }

        String id = UUID.randomUUID().toString();
        Org org = new Org(id, command.getTenantId(), command.getExternalOrgId(), command.getName(), "ACTIVE", 0, null);
        Org saved = orgRepository.save(org);

        eventPublisher.publishEvent(new OrgCreatedEvent(id, command.getTenantId()));

        return new CreateOrgResponse(saved.id(), saved.tenantId(), saved.externalOrgId(), saved.name());
    }
}
