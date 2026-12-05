package com.ajay.ledgerflow.payment.controller;

import com.ajay.ledgerflow.common.context.TenantContext;
import com.ajay.ledgerflow.invoice.service.PaymentSettlementService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentSettlementService settlementService;

    public PaymentController(PaymentSettlementService settlementService) {
        this.settlementService = settlementService;
    }

    @PostMapping("/settle")
    public ResponseEntity<PaymentSettlementService.SettlementResult> settlePayment(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody PaymentSettlementService.SettlePaymentCommand command) {
        UUID tenantId = TenantContext.getTenantId();
        PaymentSettlementService.SettlementResult result =
                settlementService.settlePayment(tenantId, idempotencyKey, command);
        return ResponseEntity.ok(result);
    }
}