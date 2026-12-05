package com.ajay.ledgerflow.invoice.repository;

import com.ajay.ledgerflow.common.entity.InvoiceStatus;
import com.ajay.ledgerflow.invoice.entity.InvoiceEntity;
import com.ajay.ledgerflow.payment.entity.PaymentEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<InvoiceEntity, UUID> {

    Optional<InvoiceEntity> findByIdAndTenantId(UUID id, UUID tenantId);

    @EntityGraph(attributePaths = "items")
    Optional<InvoiceEntity> findWithItemsByIdAndTenantId(UUID id, UUID tenantId);

    Page<InvoiceEntity> findAllByTenantId(UUID tenantId, Pageable pageable);

    Page<InvoiceEntity> findAllByTenantIdAndStatus(UUID tenantId, InvoiceStatus status, Pageable pageable);

    boolean existsByTenantIdAndInvoiceNumber(UUID tenantId, String invoiceNumber);

    @Query("""
        SELECT i FROM InvoiceEntity i
        WHERE i.status IN :eligibleStatuses
          AND i.dueDate < :today
        """)
    List<InvoiceEntity> findOverdueInvoices(
            @Param("eligibleStatuses") List<InvoiceStatus> eligibleStatuses,
            @Param("today") LocalDate today);
}
