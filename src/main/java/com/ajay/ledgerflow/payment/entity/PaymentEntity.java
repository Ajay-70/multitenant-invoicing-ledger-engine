package com.ajay.ledgerflow.payment.entity;



import com.ajay.ledgerflow.common.entity.PaymentMethod;
import com.ajay.ledgerflow.common.entity.PaymentStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "payments",
        indexes = @Index(name = "idx_payments_tenant_invoice", columnList = "tenant_id, invoice_id")
)
public class PaymentEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "invoice_id", nullable = false, updatable = false)
    private UUID invoiceId;

    @Column(name = "external_txn_ref", nullable = false, length = 120)
    private String externalTxnRef;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 32)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private PaymentStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected PaymentEntity() {}

    public static PaymentEntity settled(
            UUID id,
            UUID tenantId,
            UUID invoiceId,
            String externalTxnRef,
            BigDecimal amount,
            PaymentMethod paymentMethod) {
        PaymentEntity payment = new PaymentEntity();
        payment.id = id;
        payment.tenantId = tenantId;
        payment.invoiceId = invoiceId;
        payment.externalTxnRef = externalTxnRef;
        payment.amount = amount;
        payment.paymentMethod = paymentMethod;
        payment.status = PaymentStatus.SETTLED;
        payment.createdAt = OffsetDateTime.now();
        return payment;
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getInvoiceId() { return invoiceId; }
    public String getExternalTxnRef() { return externalTxnRef; }
    public BigDecimal getAmount() { return amount; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public PaymentStatus getStatus() { return status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}