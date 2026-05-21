package com.foxit.fusion.adminportal.infrastructure.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "role_maps")
public class RoleMapEntity {

    @Id
    @Column(name = "tenant_id", nullable = false, length = 36)
    private String tenantId;

    @Column(name = "mappings_json", columnDefinition = "text", nullable = false)
    private String mappingsJson;

    @Column(name = "default_role", nullable = false, length = 50)
    private String defaultRole;

    @Column(name = "allow_org_admin_self_assign", nullable = false)
    private boolean allowOrgAdminSelfAssign;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public RoleMapEntity() {}

    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public String getMappingsJson() { return mappingsJson; }
    public void setMappingsJson(String mappingsJson) { this.mappingsJson = mappingsJson; }

    public String getDefaultRole() { return defaultRole; }
    public void setDefaultRole(String defaultRole) { this.defaultRole = defaultRole; }

    public boolean isAllowOrgAdminSelfAssign() { return allowOrgAdminSelfAssign; }
    public void setAllowOrgAdminSelfAssign(boolean allowOrgAdminSelfAssign) { this.allowOrgAdminSelfAssign = allowOrgAdminSelfAssign; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    @PrePersist
    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }
}
