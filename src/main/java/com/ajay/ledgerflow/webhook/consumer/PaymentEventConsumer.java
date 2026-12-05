package com.ajay.ledgerflow.webhook.consumer;

import com.ajay.ledgerflow.outbox.entity.InboxProcessedEntity;
import com.ajay.ledgerflow.outbox.repository.InboxProcessedRepository;
import com.ajay.ledgerflow.webhook.dispatcher.WebhookDeliveryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

@Component
public class PaymentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventConsumer.class);
    private static final String CONSUMER_GROUP = "ledgerflow-webhook-dispatcher";

    private final InboxProcessedRepository inboxRepository;
    private final WebhookDeliveryService webhookDeliveryService;
    private final ObjectMapper objectMapper;

    public PaymentEventConsumer(
            InboxProcessedRepository inboxRepository,
            WebhookDeliveryService webhookDeliveryService,
            ObjectMapper objectMapper) {
        this.inboxRepository = inboxRepository;
        this.webhookDeliveryService = webhookDeliveryService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = {"payment.settled.events", "invoice.lifecycle.events"},
            groupId = CONSUMER_GROUP
    )
    @Transactional
    public void onEvent(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            UUID eventId = node.hasNonNull("eventId")
                    ? UUID.fromString(node.get("eventId").asText())
                    : UUID.nameUUIDFromBytes(message.getBytes());
            UUID tenantId = UUID.fromString(node.get("tenantId").asText());
            String eventType = node.hasNonNull("eventType") ? node.get("eventType").asText() : "BILLING_EVENT";

            try {
                inboxRepository.saveAndFlush(new InboxProcessedEntity(eventId, CONSUMER_GROUP));
            } catch (DataIntegrityViolationException dup) {
                log.info("Duplicate Kafka eventId={} ignored for group={}", eventId, CONSUMER_GROUP);
                return;
            }

            webhookDeliveryService.dispatch(tenantId, eventId, eventType, message);
        } catch (Exception ex) {
            log.error("Error handling Kafka billing event: {}", ex.getMessage(), ex);
            throw new IllegalStateException(ex);
        }
    }
}