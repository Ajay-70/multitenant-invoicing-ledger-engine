package com.ajay.ledgerflow.payment.repository;

import com.ajay.ledgerflow.common.entity.EntryType;
import com.ajay.ledgerflow.payment.entity.LedgerEntryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntryEntity, UUID> {

    List<LedgerEntryEntity> findAllByTenantIdAndInvoiceIdOrderByCreatedAtAsc(UUID tenantId, UUID invoiceId);

    @Query("""
            SELECT COALESSCE(SUM(l.amount),0)
            FROM LedgerEntryEntity l
            WHERE l.tenantId= :tenantId
            AND l.invoiceId=:invoiceId
            AND l.entryType=:entryType 
            """)
    BigDecimal sumByTenantAndInvoiceAndtype(
            @Param("tenantId") UUID tenantId,
            @Param("invoiceId") UUID invoice,
            @Param("entryType") EntryType entryType);


}
