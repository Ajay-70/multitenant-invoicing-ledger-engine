package com.ajay.ledgerflow.invoice.service;

import com.ajay.ledgerflow.common.entity.InvoiceStatus;
import com.ajay.ledgerflow.common.exception.BadRequestException;
import com.ajay.ledgerflow.invoice.entity.InvoiceEntity;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class InvoiceStateMachine {

    public void validateCanSend(InvoiceEntity invoice) {
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new BadRequestException(
                    "Only DRAFT invoices can be sent. Current status: " + invoice.getStatus());
        }
        if (invoice.getItems().isEmpty()) {
            throw new BadRequestException("Cannot send an invoice with no line items");
        }
    }

    public void validateCanCancel(InvoiceEntity invoice) {
        if (invoice.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new BadRequestException("Cannot cancel an invoice that already has recorded payments");
        }
        if (invoice.getStatus() == InvoiceStatus.PAID || invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BadRequestException(
                    "Invoice cannot be cancelled in status: " + invoice.getStatus());
        }
    }

    public void validateCanAcceptPayment(InvoiceEntity invoice) {
        boolean payable = invoice.getStatus() == InvoiceStatus.SENT
                || invoice.getStatus() == InvoiceStatus.PARTIALLY_PAID
                || invoice.getStatus() == InvoiceStatus.OVERDUE;
        if (!payable) {
            throw new BadRequestException(
                    "Payments are not allowed when invoice status is: " + invoice.getStatus());
        }
    }
}