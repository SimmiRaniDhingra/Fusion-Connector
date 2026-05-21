package com.foxit.fusion.adminportal.infrastructure.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "orgs",
        uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "external_org_id"}))
public class OrgEntity {

    @Id
    @Column(name = "id", nullable = false, length = 36)
    private String id;

    @Column(name = "tenant_id", nullable = false, length = 36)
    private String tenantId;

    @Column(name = "external_org_id", nullable = false)
    private String externalOrgId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "status", nullable = false, length = 50)
    private String status;

    @Column(name = "connector_count", nullable = false)
    private int connectorCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public OrgEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public String getExternalOrgId() { return externalOrgId; }
    public void setExternalOrgId(String externalOrgId) { this.externalOrgId = externalOrgId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getConnectorCount() { return connectorCount; }
    public void setConnectorCount(int connectorCount) { this.connectorCount = connectorCount; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) this.createdAt = Instant.now();
    }
}
