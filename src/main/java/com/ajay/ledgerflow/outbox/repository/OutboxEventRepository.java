package com.ajay.ledgerflow.outbox.repository;

import com.ajay.ledgerflow.outbox.entity.OutboxEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEventEntity, UUID> {

    @Query  (value = """
            SELECT * FROM outbox_events
            WHERE publish_at IS NULL
            AND (locked_until IS NULL OR locked_until< NOW())
            ORDER BY created_at ASC
            LIMIT : batchSize
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxEventEntity> cliamUnpublishedBatch(@Param("batchSize")int batchSize);

}
