package com.ajay.ledgerflow.outbox.entity;


import jakarta.persistence.*;
import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "inbox_processed")
@IdClass(InboxProcessedEntity.InboxProcessedId.class)
public class InboxProcessedEntity {

    @Id
    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;

    @Id
    @Column(name = "consumer_group", nullable = false, updatable = false, length = 100)
    private String consumerGroup;

    @Column(name = "processed_at", nullable = false, updatable = false)
    private OffsetDateTime processedAt;

    protected InboxProcessedEntity() {}

    public InboxProcessedEntity(UUID eventId, String consumerGroup) {
        this.eventId = eventId;
        this.consumerGroup = consumerGroup;
        this.processedAt = OffsetDateTime.now();
    }

    public UUID getEventId() { return eventId; }
    public String getConsumerGroup() { return consumerGroup; }
    public OffsetDateTime getProcessedAt() { return processedAt; }

    public static class InboxProcessedId implements Serializable {
        private UUID eventId;
        private String consumerGroup;

        public InboxProcessedId() {}
        public InboxProcessedId(UUID eventId, String consumerGroup) {
            this.eventId = eventId;
            this.consumerGroup = consumerGroup;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof InboxProcessedId that)) return false;
            return Objects.equals(eventId, that.eventId)
                    && Objects.equals(consumerGroup, that.consumerGroup);
        }

        @Override
        public int hashCode() {
            return Objects.hash(eventId, consumerGroup);
        }
    }
}
