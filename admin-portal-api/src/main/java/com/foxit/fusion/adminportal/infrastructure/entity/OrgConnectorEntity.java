package com.foxit.fusion.adminportal.infrastructure.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;

@Entity
@Table(name = "org_connectors",
        uniqueConstraints = @UniqueConstraint(columnNames = {"org_id", "crm_slug"}))
public class OrgConnectorEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "org_id", nullable = false, length = 64)
    private String orgId;

    @Column(name = "connector_id", nullable = false, length = 64)
    private String connectorId;

    @Column(name = "crm_slug", nullable = false, length = 100)
    private String crmSlug;

    @Column(name = "connection_mode", nullable = false, length = 50)
    private String connectionMode;

    @Column(name = "status", nullable = false, length = 50)
    private String status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "enabled_objects", nullable = false, columnDefinition = "jsonb")
    private String enabledObjectsJson;

    @Column(name = "account_token", columnDefinition = "text")
    private String accountToken;

    @Column(name = "last_synced_at")
    private Instant lastSyncedAt;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public OrgConnectorEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public String getConnectorId() { return connectorId; }
    public void setConnectorId(String connectorId) { this.connectorId = connectorId; }

    public String getCrmSlug() { return crmSlug; }
    public void setCrmSlug(String crmSlug) { this.crmSlug = crmSlug; }

    public String getConnectionMode() { return connectionMode; }
    public void setConnectionMode(String connectionMode) { this.connectionMode = connectionMode; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getEnabledObjectsJson() { return enabledObjectsJson; }
    public void setEnabledObjectsJson(String enabledObjectsJson) { this.enabledObjectsJson = enabledObjectsJson; }

    public String getAccountToken() { return accountToken; }
    public void setAccountToken(String accountToken) { this.accountToken = accountToken; }

    public Instant getLastSyncedAt() { return lastSyncedAt; }
    public void setLastSyncedAt(Instant lastSyncedAt) { this.lastSyncedAt = lastSyncedAt; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }
}
