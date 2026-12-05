package com.ajay.ledgerflow.invoice.controller;

import com.ajay.ledgerflow.common.context.TenantContext;
import com.ajay.ledgerflow.invoice.entity.InvoiceEntity;
import com.ajay.ledgerflow.invoice.repository.InvoiceRepository;
import com.ajay.ledgerflow.invoice.service.InvoiceService;
import com.ajay.ledgerflow.payment.entity.LedgerEntryEntity;
import com.ajay.ledgerflow.payment.repository.LedgerEntryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final InvoiceRepository invoiceRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    public InvoiceController(
            InvoiceService invoiceService,
            InvoiceRepository invoiceRepository,
            LedgerEntryRepository ledgerEntryRepository) {
        this.invoiceService = invoiceService;
        this.invoiceRepository = invoiceRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    @PostMapping
    public ResponseEntity<InvoiceEntity> createDraft(@RequestBody InvoiceService.CreateInvoiceCommand request) {
        UUID tenantId = TenantContext.getTenantId();
        InvoiceEntity created = invoiceService.createDraftInvoice(tenantId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/{invoiceId}/send")
    public ResponseEntity<InvoiceEntity> sendInvoice(
            @PathVariable UUID invoiceId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        UUID tenantId = TenantContext.getTenantId();
        InvoiceEntity sent = invoiceService.sendInvoice(tenantId, invoiceId, idempotencyKey);
        return ResponseEntity.ok(sent);
    }

    @GetMapping("/{invoiceId}")
    public ResponseEntity<InvoiceEntity> getInvoice(@PathVariable UUID invoiceId) {
        UUID tenantId = TenantContext.getTenantId();
        return invoiceRepository.findWithItemsByIdAndTenantId(invoiceId, tenantId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{invoiceId}/ledger")
    public ResponseEntity<List<LedgerEntryEntity>> getLedger(@PathVariable UUID invoiceId) {
        UUID tenantId = TenantContext.getTenantId();
        return ResponseEntity.ok(
                ledgerEntryRepository.findAllByTenantIdAndInvoiceIdOrderByCreatedAtAsc(tenantId, invoiceId));
    }
}