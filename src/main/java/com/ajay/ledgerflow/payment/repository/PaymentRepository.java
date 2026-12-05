package com.ajay.ledgerflow.payment.repository;

import com.ajay.ledgerflow.payment.entity.PaymentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<PaymentEntity, UUID> {

    Optional<PaymentEntity> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<PaymentEntity> findByTenantIdAndExternalTxnRef(UUID tenantId, String externalTxnRef);

    List<PaymentEntity> findAllByTenantIdAndInvoiceIdOrderByCreatedAtAsc(UUID tenantId, UUID invoiceId);
}