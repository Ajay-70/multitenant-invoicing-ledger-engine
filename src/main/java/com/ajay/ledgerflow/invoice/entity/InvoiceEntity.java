package com.ajay.ledgerflow.invoice.entity;



import com.ajay.ledgerflow.common.entity.InvoiceStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "invoices",
        indexes = @Index(name = "idx_invoices_tenant_status_due", columnList = "tenant_id, status, due_date")
)
public class InvoiceEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "invoice_number", nullable = false, length = 50)
    private String invoiceNumber;

    @Column(name = "customer_name", nullable = false, length = 150)
    private String customerName;

    @Column(name = "customer_email", nullable = false, length = 150)
    private String customerEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private InvoiceStatus status;

    @Column(name = "subtotal_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal subtotalAmount;

    @Column(name = "tax_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal taxAmount;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "paid_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal paidAmount;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<com.ajay.Multi_Tenant.invoice.entity.InvoiceItemEntity> items = new ArrayList<>();

    protected InvoiceEntity() {}

    public static InvoiceEntity createDraft(
            UUID id,
            UUID tenantId,
            String invoiceNumber,
            String customerName,
            String customerEmail,
            BigDecimal subtotalAmount,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            LocalDate dueDate) {
        InvoiceEntity invoice = new InvoiceEntity();
        invoice.id = id;
        invoice.tenantId = tenantId;
        invoice.invoiceNumber = invoiceNumber;
        invoice.customerName = customerName;
        invoice.customerEmail = customerEmail;
        invoice.status = InvoiceStatus.DRAFT;
        invoice.subtotalAmount = subtotalAmount;
        invoice.taxAmount = taxAmount;
        invoice.totalAmount = totalAmount;
        invoice.paidAmount = BigDecimal.ZERO;
        invoice.dueDate = dueDate;
        invoice.createdAt = OffsetDateTime.now();
        invoice.updatedAt = OffsetDateTime.now();
        return invoice;
    }

    public void addItem(com.ajay.Multi_Tenant.invoice.entity.InvoiceItemEntity item) {
        items.add(item);
        item.attachToInvoice(this);
    }

    public void markSent() {
        this.status = InvoiceStatus.SENT;
        this.updatedAt = OffsetDateTime.now();
    }

    public void applyPayment(BigDecimal paymentAmount) {
        this.paidAmount = this.paidAmount.add(paymentAmount);
        BigDecimal remaining = this.totalAmount.subtract(this.paidAmount);
        this.status = remaining.compareTo(BigDecimal.ZERO) == 0
                ? InvoiceStatus.PAID
                : InvoiceStatus.PARTIALLY_PAID;
        this.updatedAt = OffsetDateTime.now();
    }

    public void markOverdue() {
        this.status = InvoiceStatus.OVERDUE;
        this.updatedAt = OffsetDateTime.now();
    }

    public void cancel() {
        this.status = InvoiceStatus.CANCELLED;
        this.updatedAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public String getCustomerName() { return customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public InvoiceStatus getStatus() { return status; }
    public BigDecimal getSubtotalAmount() { return subtotalAmount; }
    public BigDecimal getTaxAmount() { return taxAmount; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public BigDecimal getPaidAmount() { return paidAmount; }
    public LocalDate getDueDate() { return dueDate; }
    public Long getVersion() { return version; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public List<com.ajay.Multi_Tenant.invoice.entity.InvoiceItemEntity> getItems() { return items; }
}