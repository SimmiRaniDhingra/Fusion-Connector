package com.foxit.fusion.adminportal.infrastructure.repository;

import com.foxit.fusion.adminportal.infrastructure.entity.ApiKeyEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Repository
public interface PostgresApiKeyRepository extends JpaRepository<ApiKeyEntity, String> {

    /** Find all active (non-revoked) keys for a tenant with a given prefix. */
    @Query("SELECT k FROM ApiKeyEntity k WHERE k.tenantId = :tenantId AND k.prefix = :prefix AND k.revokedAt IS NULL")
    List<ApiKeyEntity> findActiveByTenantIdAndPrefix(@Param("tenantId") String tenantId,
                                                     @Param("prefix") String prefix);

    /** Revoke all active keys for a tenant (used on rotation). */
    @Modifying
    @Transactional
    @Query("UPDATE ApiKeyEntity k SET k.revokedAt = :now WHERE k.tenantId = :tenantId AND k.revokedAt IS NULL")
    void revokeAllForTenant(@Param("tenantId") String tenantId, @Param("now") Instant now);

    /** Update last_used_at for a specific key. */
    @Modifying
    @Transactional
    @Query("UPDATE ApiKeyEntity k SET k.lastUsedAt = :now WHERE k.id = :id")
    void updateLastUsedAt(@Param("id") String id, @Param("now") Instant now);
}
