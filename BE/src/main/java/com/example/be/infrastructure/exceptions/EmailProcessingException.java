package com.example.be.infrastructure.exceptions;

import org.springframework.http.HttpStatus;

public class EmailProcessingException extends BaseApplicationException {

    public EmailProcessingException(String message) {
        super(ErrorCode.EMAIL_PROCESSING, message, HttpStatus.INTERNAL_SERVER_ERROR, null, null, null, null, null);
    }

    public EmailProcessingException(String message, Throwable cause) {
        super(ErrorCode.EMAIL_PROCESSING, message, HttpStatus.INTERNAL_SERVER_ERROR, null, null, null, null, cause);
    }
}
