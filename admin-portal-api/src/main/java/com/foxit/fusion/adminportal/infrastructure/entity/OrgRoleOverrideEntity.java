package com.foxit.fusion.adminportal.infrastructure.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "org_role_overrides",
       uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "org_id"}))
public class OrgRoleOverrideEntity {

    @Id
    @Column(name = "id", nullable = false, length = 36)
    private String id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "org_id", nullable = false, length = 64)
    private String orgId;

    @Column(name = "mappings_json", columnDefinition = "text", nullable = false)
    private String mappingsJson;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public OrgRoleOverrideEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public String getMappingsJson() { return mappingsJson; }
    public void setMappingsJson(String mappingsJson) { this.mappingsJson = mappingsJson; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    @PrePersist
    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }
}
