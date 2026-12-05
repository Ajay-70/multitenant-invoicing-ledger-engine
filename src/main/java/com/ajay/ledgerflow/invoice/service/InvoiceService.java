package com.ajay.ledgerflow.invoice.service;

import com.ajay.ledgerflow.common.exception.BadRequestException;
import com.ajay.ledgerflow.common.exception.ConflictException;
import com.ajay.ledgerflow.common.exception.NotFoundException;
import com.ajay.ledgerflow.invoice.entity.InvoiceEntity;
import com.ajay.ledgerflow.invoice.entity.InvoiceItemEntity;
import com.ajay.ledgerflow.invoice.repository.InvoiceRepository;
import com.ajay.ledgerflow.outbox.entity.OutboxEventEntity;
import com.ajay.ledgerflow.outbox.repository.OutboxEventRepository;
import com.ajay.ledgerflow.payment.entity.LedgerEntryEntity;
import com.ajay.ledgerflow.payment.repository.LedgerEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class InvoiceService {

    private static final BigDecimal DEFAULT_TAX_RATE = new BigDecimal("0.18"); // 18% GST example
    private static final String INVOICE_TOPIC = "invoice.lifecycle.events";

    private final InvoiceRepository invoiceRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final InvoiceStateMachine stateMachine;
    private final ObjectMapper objectMapper;

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            LedgerEntryRepository ledgerEntryRepository,
            OutboxEventRepository outboxEventRepository,
            InvoiceStateMachine stateMachine,
            ObjectMapper objectMapper) {
        this.invoiceRepository = invoiceRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.stateMachine = stateMachine;
        this.objectMapper = objectMapper;
    }

    public record LineItemInput(String description, BigDecimal quantity, BigDecimal unitPrice) {}

    public record CreateInvoiceCommand(
            String invoiceNumber,
            String customerName,
            String customerEmail,
            LocalDate dueDate,
            List<LineItemInput> items) {}

    @Transactional
    public InvoiceEntity createDraftInvoice(UUID tenantId, CreateInvoiceCommand cmd) {
        if (invoiceRepository.existsByTenantIdAndInvoiceNumber(tenantId, cmd.invoiceNumber())) {
            throw new ConflictException("Invoice number already exists for this tenant: " + cmd.invoiceNumber());
        }
        if (cmd.items() == null || cmd.items().isEmpty()) {
            throw new BadRequestException("At least one invoice item is required");
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        InvoiceEntity invoice = InvoiceEntity.createDraft(
                UUID.randomUUID(),
                tenantId,
                cmd.invoiceNumber(),
                cmd.customerName(),
                cmd.customerEmail(),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ONE, // temporary placeholder before computing items
                cmd.dueDate()
        );

        for (LineItemInput item : cmd.items()) {
            BigDecimal lineTotal = item.quantity()
                    .multiply(item.unitPrice())
                    .setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);

            InvoiceItemEntity itemEntity = new InvoiceItemEntity(
                    UUID.randomUUID(),
                    tenantId,
                    item.description(),
                    item.quantity(),
                    item.unitPrice(),
                    lineTotal
            );
            invoice.addItem(itemEntity);
        }

        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = subtotal.multiply(DEFAULT_TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(tax).setScale(2, RoundingMode.HALF_UP);

        // Rebuild cleanly with exact computed totals
        InvoiceEntity finalizedDraft = InvoiceEntity.createDraft(
                invoice.getId(),
                tenantId,
                cmd.invoiceNumber(),
                cmd.customerName(),
                cmd.customerEmail(),
                subtotal,
                tax,
                total,
                cmd.dueDate()
        );
        invoice.getItems().forEach(finalizedDraft::addItem);

        return invoiceRepository.save(finalizedDraft);
    }

    @Transactional
    public InvoiceEntity sendInvoice(UUID tenantId, UUID invoiceId, String idempotencyKey) {
        InvoiceEntity invoice = (InvoiceEntity) invoiceRepository.findWithItemsByIdAndTenantId(invoiceId, tenantId)
                .orElseThrow(() -> new NotFoundException("Invoice not found: " + invoiceId));

        stateMachine.validateCanSend(invoice);
        invoice.markSent();
        InvoiceEntity saved = invoiceRepository.save(invoice);

        // Post DEBIT entry to ledger (amount owed = totalAmount)
        ledgerEntryRepository.save(LedgerEntryEntity.debit(
                UUID.randomUUID(),
                tenantId,
                saved.getId(),
                saved.getTotalAmount(),
                saved.getTotalAmount(),
                idempotencyKey != null ? idempotencyKey : "SEND-" + saved.getId()
        ));

        // Append outbox event in same DB transaction
        outboxEventRepository.save(new OutboxEventEntity(
                UUID.randomUUID(),
                tenantId,
                "INVOICE",
                saved.getId(),
                "INVOICE_SENT",
                INVOICE_TOPIC,
                toJson(Map.of(
                        "invoiceId", saved.getId(),
                        "tenantId", tenantId,
                        "invoiceNumber", saved.getInvoiceNumber(),
                        "customerEmail", saved.getCustomerEmail(),
                        "totalAmount", saved.getTotalAmount()
                ))
        ));

        return saved;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize outbox payload", ex);
        }
    }
}