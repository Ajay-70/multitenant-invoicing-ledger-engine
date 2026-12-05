package com.ajay.ledgerflow.common.idempotency.repository;

import com.ajay.ledgerflow.common.idempotency.entity.IdempotencyKeyEntity;
import com.ajay.ledgerflow.outbox.entity.InboxProcessedEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface IdempotencyKeyRepository
        extends JpaRepository<IdempotencyKeyEntity, IdempotencyKeyEntity.IdempotencyKeyId> {

    Optional<IdempotencyKeyEntity> findByTenantIdAndIdempotencyKey(
            UUID tenantId,
            String idempotencyKey
    );

    @Modifying
    @Query("DELETE FROM IdempotencyKeyEntity k WHERE k.expiresAt < :now")
    int deleteExpireKeys(@Param("now") OffsetDateTime now);
}