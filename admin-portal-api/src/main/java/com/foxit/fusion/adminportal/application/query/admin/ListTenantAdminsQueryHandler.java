package com.foxit.fusion.adminportal.application.query.admin;

import com.foxit.fusion.adminportal.domain.repository.AdminUserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ListTenantAdminsQueryHandler {

    private final AdminUserRepository adminUserRepository;

    public ListTenantAdminsQueryHandler(AdminUserRepository adminUserRepository) {
        this.adminUserRepository = adminUserRepository;
    }

    public ListAdminsResponse handle(ListTenantAdminsQuery query) {
        List<AdminUserResponse> admins = adminUserRepository.findAllByTenantId(query.getTenantId()).stream()
                .map(u -> new AdminUserResponse(u.id(), u.email(), u.state(), u.role()))
                .collect(Collectors.toList());
        return new ListAdminsResponse(admins);
    }
}
