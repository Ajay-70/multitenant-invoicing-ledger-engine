package com.ajay.ledgerflow.payment.entity;



import com.ajay.ledgerflow.common.entity.EntryType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "ledger_entries",
        indexes = @Index(name = "idx_ledger_tenant_invoice_time", columnList = "tenant_id, invoice_id, created_at")
)
public class LedgerEntryEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "invoice_id", nullable = false, updatable = false)
    private UUID invoiceId;

    @Column(name = "payment_id", updatable = false)
    private UUID paymentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, updatable = false, length = 12)
    private EntryType entryType;

    @Column(name = "amount", nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "balance_after", nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    @Column(name = "idempotency_key", nullable = false, updatable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected LedgerEntryEntity() {}

    public static LedgerEntryEntity debit(
            UUID id,
            UUID tenantId,
            UUID invoiceId,
            BigDecimal amount,
            BigDecimal balanceAfter,
            String idempotencyKey) {
        LedgerEntryEntity entry = new LedgerEntryEntity();
        entry.id = id;
        entry.tenantId = tenantId;
        entry.invoiceId = invoiceId;
        entry.paymentId = null;
        entry.entryType = EntryType.DEBIT;
        entry.amount = amount;
        entry.balanceAfter = balanceAfter;
        entry.idempotencyKey = idempotencyKey;
        entry.createdAt = OffsetDateTime.now();
        return entry;
    }

    public static LedgerEntryEntity credit(
            UUID id,
            UUID tenantId,
            UUID invoiceId,
            UUID paymentId,
            BigDecimal amount,
            BigDecimal balanceAfter,
            String idempotencyKey) {
        LedgerEntryEntity entry = new LedgerEntryEntity();
        entry.id = id;
        entry.tenantId = tenantId;
        entry.invoiceId = invoiceId;
        entry.paymentId = paymentId;
        entry.entryType = EntryType.CREDIT;
        entry.amount = amount;
        entry.balanceAfter = balanceAfter;
        entry.idempotencyKey = idempotencyKey;
        entry.createdAt = OffsetDateTime.now();
        return entry;
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getInvoiceId() { return invoiceId; }
    public UUID getPaymentId() { return paymentId; }
    public EntryType getEntryType() { return entryType; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}