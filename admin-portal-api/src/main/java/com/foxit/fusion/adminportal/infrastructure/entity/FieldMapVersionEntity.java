package com.foxit.fusion.adminportal.infrastructure.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;

@Entity
@Table(name = "field_map_versions",
        uniqueConstraints = @UniqueConstraint(columnNames = {"field_map_id", "version"}))
public class FieldMapVersionEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "field_map_id", nullable = false, length = 64)
    private String fieldMapId;

    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "version", nullable = false)
    private int version;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "entries", nullable = false, columnDefinition = "jsonb")
    private String entriesJson;

    @Column(name = "created_by", length = 255)
    private String createdBy;

    @Column(name = "change_note", columnDefinition = "text")
    private String changeNote;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public FieldMapVersionEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFieldMapId() { return fieldMapId; }
    public void setFieldMapId(String fieldMapId) { this.fieldMapId = fieldMapId; }

    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    public String getEntriesJson() { return entriesJson; }
    public void setEntriesJson(String entriesJson) { this.entriesJson = entriesJson; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public String getChangeNote() { return changeNote; }
    public void setChangeNote(String changeNote) { this.changeNote = changeNote; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) this.createdAt = Instant.now();
    }
}
