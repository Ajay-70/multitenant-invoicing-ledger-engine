package com.ajay.ledgerflow.common.idempotency.entity;



import com.ajay.ledgerflow.common.entity.IdempotencyStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
        name = "idempotency_keys",
        indexes = @Index(name = "idx_idempotency_expires", columnList = "expires_at")
)
@IdClass(IdempotencyKeyEntity.IdempotencyKeyId.class)
public class IdempotencyKeyEntity {

    @Id
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Id
    @Column(name = "idempotency_key", nullable = false, updatable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "endpoint_path", nullable = false, length = 200)
    private String endpointPath;

    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private IdempotencyStatus status;

    @Column(name = "http_status")
    private Integer httpStatus;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "response_body", columnDefinition = "jsonb")
    private String responseBody;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    protected IdempotencyKeyEntity() {}

    public IdempotencyKeyEntity(
            UUID tenantId,
            String idempotencyKey,
            String endpointPath,
            String requestHash,
            OffsetDateTime expiresAt) {
        this.tenantId = tenantId;
        this.idempotencyKey = idempotencyKey;
        this.endpointPath = endpointPath;
        this.requestHash = requestHash;
        this.status = IdempotencyStatus.IN_PROGRESS;
        this.createdAt = OffsetDateTime.now();
        this.expiresAt = expiresAt;
    }

    public void complete(int httpStatus, String responseBody) {
        this.status = IdempotencyStatus.COMPLETED;
        this.httpStatus = httpStatus;
        this.responseBody = responseBody;
    }

    public void fail(int httpStatus) {
        this.status = IdempotencyStatus.FAILED;
        this.httpStatus = httpStatus;
    }

    public UUID getTenantId() { return tenantId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getEndpointPath() { return endpointPath; }
    public String getRequestHash() { return requestHash; }
    public IdempotencyStatus getStatus() { return status; }
    public Integer getHttpStatus() { return httpStatus; }
    public String getResponseBody() { return responseBody; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }

    public static class IdempotencyKeyId implements Serializable {
        private UUID tenantId;
        private String idempotencyKey;

        public IdempotencyKeyId() {}
        public IdempotencyKeyId(UUID tenantId, String idempotencyKey) {
            this.tenantId = tenantId;
            this.idempotencyKey = idempotencyKey;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof IdempotencyKeyId that)) return false;
            return Objects.equals(tenantId, that.tenantId)
                    && Objects.equals(idempotencyKey, that.idempotencyKey);
        }

        @Override
        public int hashCode() {
            return Objects.hash(tenantId, idempotencyKey);
        }
    }
}