package com.ajay.ledgerflow.invoice.service;

import com.ajay.ledgerflow.common.entity.PaymentMethod;
import com.ajay.ledgerflow.common.exception.BadRequestException;
import com.ajay.ledgerflow.common.exception.ConflictException;
import com.ajay.ledgerflow.common.exception.NotFoundException;
import com.ajay.ledgerflow.common.idempotency.service.IdempotencyService;
import com.ajay.ledgerflow.invoice.entity.InvoiceEntity;
import com.ajay.ledgerflow.invoice.repository.InvoiceRepository;
import com.ajay.ledgerflow.outbox.entity.OutboxEventEntity;
import com.ajay.ledgerflow.outbox.repository.OutboxEventRepository;
import com.ajay.ledgerflow.payment.entity.LedgerEntryEntity;
import com.ajay.ledgerflow.payment.entity.PaymentEntity;
import com.ajay.ledgerflow.payment.repository.LedgerEntryRepository;
import com.ajay.ledgerflow.payment.repository.PaymentRepository;
import jakarta.persistence.OptimisticLockException;
import org.hibernate.StaleObjectStateException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentSettlementService {

    private static final String PAYMENT_TOPIC = "payment.settled.events";

    private final IdempotencyService idempotencyService;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final InvoiceStateMachine stateMachine;
    private final ObjectMapper objectMapper;

    public PaymentSettlementService(
            IdempotencyService idempotencyService,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            LedgerEntryRepository ledgerEntryRepository,
            OutboxEventRepository outboxEventRepository,
            InvoiceStateMachine stateMachine,
            ObjectMapper objectMapper) {
        this.idempotencyService = idempotencyService;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.stateMachine = stateMachine;
        this.objectMapper = objectMapper;
    }

    public record SettlePaymentCommand(
            UUID invoiceId,
            String externalTxnRef,
            BigDecimal amount,
            PaymentMethod paymentMethod) {}

    public record SettlementResult(
            UUID paymentId,
            UUID invoiceId,
            String invoiceStatus,
            BigDecimal amountSettled,
            BigDecimal remainingBalance) {}

    public SettlementResult settlePayment(
            UUID tenantId,
            String idempotencyKey,
            SettlePaymentCommand command) {

        String requestHash = idempotencyService.hashPayload(command);
        IdempotencyService.AcquiredKey acquired = idempotencyService.acquireOrReplay(
                tenantId, idempotencyKey, "/api/v1/payments/settle", requestHash);

        if (acquired.replay()) {
            try {
                return objectMapper.readValue(acquired.responseBody(), SettlementResult.class);
            } catch (Exception ex) {
                throw new IllegalStateException("Failed to deserialize cached idempotent response", ex);
            }
        }

        try {
            SettlementResult result = executeAtomicSettlement(tenantId, idempotencyKey, command);
            idempotencyService.markCompleted(tenantId, idempotencyKey, 200, result);
            return result;
        } catch (OptimisticLockException | StaleObjectStateException ex) {
            idempotencyService.markFailed(tenantId, idempotencyKey, 409);
            throw new ConflictException("Invoice was updated concurrently; please retry");
        } catch (RuntimeException ex) {
            idempotencyService.markFailed(tenantId, idempotencyKey, 422);
            throw ex;
        }
    }

    @Transactional
    protected SettlementResult executeAtomicSettlement(
            UUID tenantId,
            String idempotencyKey,
            SettlePaymentCommand command) {

        if (command.amount() == null || command.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Payment amount must be greater than zero");
        }

        BigDecimal paymentAmount = command.amount().setScale(2, RoundingMode.HALF_UP);

        InvoiceEntity invoice = (InvoiceEntity) invoiceRepository.findByIdAndTenantId(command.invoiceId(), tenantId)
                .orElseThrow(() -> new NotFoundException("Invoice not found: " + command.invoiceId()));

        stateMachine.validateCanAcceptPayment(invoice);

        BigDecimal remainingBefore = invoice.getTotalAmount().subtract(invoice.getPaidAmount());
        if (paymentAmount.compareTo(remainingBefore) > 0) {
            throw new BadRequestException(
                    "Payment amount (" + paymentAmount + ") exceeds remaining balance (" + remainingBefore + ")");
        }

        PaymentEntity payment = paymentRepository.save(PaymentEntity.settled(
                UUID.randomUUID(),
                tenantId,
                invoice.getId(),
                command.externalTxnRef(),
                paymentAmount,
                command.paymentMethod()
        ));

        invoice.applyPayment(paymentAmount);
        InvoiceEntity savedInvoice = invoiceRepository.saveAndFlush(invoice); // Triggers @Version check early

        BigDecimal remainingAfter = savedInvoice.getTotalAmount().subtract(savedInvoice.getPaidAmount());

        ledgerEntryRepository.save(LedgerEntryEntity.credit(
                UUID.randomUUID(),
                tenantId,
                savedInvoice.getId(),
                payment.getId(),
                paymentAmount,
                remainingAfter,
                idempotencyKey
        ));

        outboxEventRepository.save(new OutboxEventEntity(
                UUID.randomUUID(),
                tenantId,
                "PAYMENT",
                savedInvoice.getId(),
                "PAYMENT_SETTLED",
                PAYMENT_TOPIC,
                toJson(Map.of(
                        "paymentId", payment.getId(),
                        "invoiceId", savedInvoice.getId(),
                        "tenantId", tenantId,
                        "amountSettled", paymentAmount,
                        "remainingBalance", remainingAfter,
                        "invoiceStatus", savedInvoice.getStatus().name()
                ))
        ));

        return new SettlementResult(
                payment.getId(),
                savedInvoice.getId(),
                savedInvoice.getStatus().name(),
                paymentAmount,
                remainingAfter
        );
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize payment outbox payload", ex);
        }
    }
}