package com.ajay.ledgerflow.common.exception;

import org.springframework.http.HttpStatus;

public class ConflictException extends DomainException {
    public ConflictException(String message) {
        super(message, HttpStatus.CONFLICT);
    }
}