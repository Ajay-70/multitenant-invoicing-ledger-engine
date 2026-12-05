package com.ajay.ledgerflow.common.idempotency.service;

import com.ajay.ledgerflow.common.entity.IdempotencyStatus;
import com.ajay.ledgerflow.common.exception.BadRequestException;
import com.ajay.ledgerflow.common.exception.ConflictException;
import com.ajay.ledgerflow.common.idempotency.entity.IdempotencyKeyEntity;
import com.ajay.ledgerflow.common.idempotency.repository.IdempotencyKeyRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class IdempotencyService {

    private static final long DEFAULT_TTL_HOURS = 24;

    private final IdempotencyKeyRepository repository;
    private final ObjectMapper objectMapper;

    public IdempotencyService(IdempotencyKeyRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public record AcquiredKey(boolean replay, String responseBody) {}

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AcquiredKey acquireOrReplay(
            UUID tenantId,
            String idempotencyKey,
            String endpointPath,
            String requestHash) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BadRequestException("Missing required Idempotency-Key header");
        }

        Optional<IdempotencyKeyEntity> existingOpt =
                repository.findByTenantIdAndIdempotencyKey(tenantId, idempotencyKey);

        if (existingOpt.isPresent()) {
            IdempotencyKeyEntity existing = existingOpt.get();
            if (!existing.getRequestHash().equals(requestHash)) {
                throw new ConflictException("Idempotency-Key reused with a different request payload");
            }
            if (existing.getStatus() == IdempotencyStatus.COMPLETED) {
                return new AcquiredKey(true, existing.getResponseBody());
            }
            if (existing.getStatus() == IdempotencyStatus.IN_PROGRESS) {
                throw new ConflictException("A request with this Idempotency-Key is currently in progress");
            }
        }

        try {
            IdempotencyKeyEntity entity = new IdempotencyKeyEntity(
                    tenantId,
                    idempotencyKey,
                    endpointPath,
                    requestHash,
                    OffsetDateTime.now().plusHours(DEFAULT_TTL_HOURS)
            );
            repository.saveAndFlush(entity);
            return new AcquiredKey(false, null);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Concurrent request detected for Idempotency-Key: " + idempotencyKey);
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markCompleted(UUID tenantId, String idempotencyKey, int httpStatus, Object responsePayload) {
        repository.findByTenantIdAndIdempotencyKey(tenantId, idempotencyKey).ifPresent(entity -> {
            try {
                String json = objectMapper.writeValueAsString(responsePayload);
                entity.complete(httpStatus, json);
                repository.save(entity);
            } catch (Exception ex) {
                throw new IllegalStateException("Failed to serialize idempotent response", ex);
            }
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(UUID tenantId, String idempotencyKey, int httpStatus) {
        repository.findByTenantIdAndIdempotencyKey(tenantId, idempotencyKey).ifPresent(entity -> {
            entity.fail(httpStatus);
            repository.save(entity);
        });
    }

    public String hashPayload(Object payload) {
        try {
            byte[] raw = objectMapper.writeValueAsBytes(payload);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to hash request payload", ex);
        }
    }
}