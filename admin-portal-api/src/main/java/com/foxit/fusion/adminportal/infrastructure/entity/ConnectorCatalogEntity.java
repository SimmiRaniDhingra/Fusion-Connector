package com.foxit.fusion.adminportal.infrastructure.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;

@Entity
@Table(name = "connector_catalog")
public class ConnectorCatalogEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "crm_slug", nullable = false, unique = true, length = 100)
    private String crmSlug;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "tier", nullable = false, length = 50)
    private String tier;

    @Column(name = "auth_type", nullable = false, length = 50)
    private String authType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "enabled_objects", nullable = false, columnDefinition = "jsonb")
    private String enabledObjectsJson;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public ConnectorCatalogEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCrmSlug() { return crmSlug; }
    public void setCrmSlug(String crmSlug) { this.crmSlug = crmSlug; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getTier() { return tier; }
    public void setTier(String tier) { this.tier = tier; }

    public String getAuthType() { return authType; }
    public void setAuthType(String authType) { this.authType = authType; }

    public String getEnabledObjectsJson() { return enabledObjectsJson; }
    public void setEnabledObjectsJson(String enabledObjectsJson) { this.enabledObjectsJson = enabledObjectsJson; }

    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) this.createdAt = Instant.now();
    }
}
