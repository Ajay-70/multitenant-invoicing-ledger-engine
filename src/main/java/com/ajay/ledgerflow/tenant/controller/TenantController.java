package com.ajay.ledgerflow.tenant.controller;

import com.ajay.ledgerflow.tenant.entity.TenantEntity;
import com.ajay.ledgerflow.tenant.repository.TenantRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tenants")
public class TenantController {

    private final TenantRepository tenantRepository;

    public TenantController(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    public record CreateTenantRequest(String name, String currencyCode, String webhookUrl) {}

    @PostMapping
    public ResponseEntity<TenantEntity> createTenant(@RequestBody CreateTenantRequest request) {
        String currency = (request.currencyCode() == null || request.currencyCode().isBlank())
                ? "INR"
                : request.currencyCode().trim().toUpperCase();
        String secret = "whsec_" + UUID.randomUUID().toString().replace("-", "");

        TenantEntity saved = tenantRepository.save(new TenantEntity(
                UUID.randomUUID(),
                request.name(),
                currency,
                request.webhookUrl(),
                secret
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping("/{tenantId}")
    public ResponseEntity<TenantEntity> getTenant(@PathVariable UUID tenantId) {
        return tenantRepository.findById(tenantId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}