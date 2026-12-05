package com.ajay.ledgerflow.outbox.repository;

import com.ajay.ledgerflow.outbox.entity.InboxProcessedEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InboxProcessedRepository extends JpaRepository<InboxProcessedEntity, InboxProcessedEntity.InboxProcessedId> {
}
