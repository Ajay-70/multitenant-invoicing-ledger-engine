package com.ajay.ledgerflow.outbox.poller;

import com.ajay.ledgerflow.outbox.entity.OutboxEventEntity;
import com.ajay.ledgerflow.outbox.repository.OutboxEventRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class OutboxPollerJob {

    private static final Logger log = LoggerFactory.getLogger(OutboxPollerJob.class);

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final int batchSize;
    private final long lockSeconds;

    public OutboxPollerJob(
            OutboxEventRepository outboxEventRepository,
            KafkaTemplate<String, String> kafkaTemplate,
            @Value("${ledgerflow.outbox.batch-size:50}") int batchSize,
            @Value("${ledgerflow.outbox.lock-seconds:30}") long lockSeconds) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.batchSize = batchSize;
        this.lockSeconds = lockSeconds;
    }

    @Scheduled(fixedDelayString = "${ledgerflow.outbox.poll-ms:500}")
    @Transactional
    public void pollAndPublish() {
        List<OutboxEventEntity> events = outboxEventRepository.claimUnpublishedBatch(batchSize);
        if (events.isEmpty()) {
            return;
        }

        OffsetDateTime now = OffsetDateTime.now();
        for (OutboxEventEntity event : events) {
            try {
                kafkaTemplate.send(
                        event.getTopicName(),
                        event.getAggregateId().toString(),
                        event.getPayload()
                ).get(5, TimeUnit.SECONDS);

                event.markPublished(OffsetDateTime.now());
            } catch (Exception ex) {
                event.incrementRetry(now.plusSeconds(lockSeconds));
                log.warn("Failed publishing outbox event id={} topic={}: {}",
                        event.getId(), event.getTopicName(), ex.getMessage());
            }
        }
    }
}