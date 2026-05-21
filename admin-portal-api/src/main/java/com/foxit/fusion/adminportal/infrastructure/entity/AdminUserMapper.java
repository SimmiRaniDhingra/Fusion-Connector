package com.foxit.fusion.adminportal.infrastructure.entity;

import com.foxit.fusion.adminportal.domain.model.AdminState;
import com.foxit.fusion.adminportal.domain.model.AdminUser;
import com.foxit.fusion.adminportal.domain.model.ImsRole;
import org.springframework.stereotype.Component;

@Component
public class AdminUserMapper {

    public AdminUserEntity toEntity(AdminUser domain) {
        AdminUserEntity entity = new AdminUserEntity();
        entity.setId(domain.id());
        entity.setTenantId(domain.tenantId());
        entity.setOrgId(domain.orgId());
        entity.setEmail(domain.email());
        entity.setExternalUserId(domain.externalUserId());
        entity.setState(domain.state().name());
        entity.setRole(domain.role().name());
        return entity;
    }

    public AdminUser toDomain(AdminUserEntity entity) {
        return new AdminUser(
                entity.getId(),
                entity.getTenantId(),
                entity.getOrgId(),
                entity.getEmail(),
                entity.getExternalUserId(),
                AdminState.valueOf(entity.getState()),
                ImsRole.valueOf(entity.getRole())
        );
    }
}
