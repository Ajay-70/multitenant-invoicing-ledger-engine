package com.ajay.ledgerflow.invoice.entity;

import com.ajay.ledgerflow.payment.entity.PaymentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<InvoiceEntity, UUID> {

    Optional<InvoiceEntity> findByIdTenantId(UUID id, UUID tenantId);

    Optional<PaymentEntity> findByTenantIdAndExternalTxnRef(UUID tenanId,String externalTxnRef);

    List<PaymentEntity> findAllBYTenantIdAndInvoiceIdOrderByCreatedAtAsc(UUID  tenantId,UUID invoiceId);

}
