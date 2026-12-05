package com.ajay.ledgerflow.common.idempotency.repository;

import com.ajay.ledgerflow.common.idempotency.entity.IdempotencyKeyEntity;
import com.ajay.ledgerflow.outbox.entity.InboxProcessedEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface IdempotencyKeyRepository extends JpaRepository<InboxProcessedEntity, InboxProcessedEntity.InboxProcessedId> {

    Optional<IdempotencyKeyEntity> findByTenantIdAndIdempotancyKey(UUID tenantId, String IdempotancyKey);

    @Modifying
    @Query("DELETE FROM IdempotancyKeyEntity k WHERE k.expiresAt < :now")
    int deleteExpireKeys(@Param("now")OffsetDateTime now);

}
