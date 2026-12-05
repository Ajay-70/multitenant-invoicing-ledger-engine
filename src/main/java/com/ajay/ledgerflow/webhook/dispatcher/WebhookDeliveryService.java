package com.ajay.ledgerflow.webhook.dispatcher;

import com.ajay.ledgerflow.tenant.entity.TenantEntity;
import com.ajay.ledgerflow.tenant.repository.TenantRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class WebhookDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(WebhookDeliveryService.class);
    private static final String DLQ_TOPIC = "webhook.outbound.dlq";
    private static final int MAX_ATTEMPTS = 4;

    private final TenantRepository tenantRepository;
    private final HmacSignatureService hmacSignatureService;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final RestClient restClient;

    public WebhookDeliveryService(
            TenantRepository tenantRepository,
            HmacSignatureService hmacSignatureService,
            KafkaTemplate<String, String> kafkaTemplate) {
        this.tenantRepository = tenantRepository;
        this.hmacSignatureService = hmacSignatureService;
        this.kafkaTemplate = kafkaTemplate;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public void dispatch(UUID tenantId, UUID eventId, String eventType, String rawPayload) {
        TenantEntity tenant = tenantRepository.findByIdAndActiveTrue(tenantId).orElse(null);
        if (tenant == null || tenant.getWebhookUrl() == null || tenant.getWebhookUrl().isBlank()) {
            log.debug("No active webhook URL configured for tenantId={}", tenantId);
            return;
        }

        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        String signature = hmacSignatureService.sign(tenant.getWebhookSecret(), timestamp, rawPayload);

        long backoffMs = 500L;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                restClient.post()
                        .uri(tenant.getWebhookUrl())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-LedgerFlow-Event-Id", eventId.toString())
                        .header("X-LedgerFlow-Event-Type", eventType)
                        .header("X-LedgerFlow-Timestamp", timestamp)
                        .header("X-LedgerFlow-Signature", signature)
                        .body(rawPayload)
                        .retrieve()
                        .toBodilessEntity();

                log.info("Delivered webhook eventId={} to tenantId={} on attempt={}", eventId, tenantId, attempt);
                return;
            } catch (Exception ex) {
                log.warn("Webhook attempt {}/{} failed for eventId={} tenantId={}: {}",
                        attempt, MAX_ATTEMPTS, eventId, tenantId, ex.getMessage());
                if (attempt == MAX_ATTEMPTS) {
                    sendToDlq(tenantId, eventId, rawPayload);
                    return;
                }
                sleepQuietly(backoffMs);
                backoffMs *= 2;
            }
        }
    }

    private void sendToDlq(UUID tenantId, UUID eventId, String rawPayload) {
        kafkaTemplate.send(DLQ_TOPIC, tenantId.toString(), rawPayload);
        log.error("Moved webhook eventId={} for tenantId={} to DLQ topic={}", eventId, tenantId, DLQ_TOPIC);
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}