package com.example.be.infrastructure.exceptions;

import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Thrown for validation failures and user input errors.
 */
public class ValidationException extends BaseApplicationException {

    public ValidationException(String message) {
        this(message, ErrorCode.VALIDATION_BAD_REQUEST.getCode());
    }

    public ValidationException(String message, String errorCode) {
        super(ErrorCode.VALIDATION_BAD_REQUEST, message, HttpStatus.BAD_REQUEST, errorCode, null, null, null, null);
    }

    public ValidationException(String message, Map<String, String> fieldErrors) {
        super(ErrorCode.VALIDATION_BAD_REQUEST, message, HttpStatus.BAD_REQUEST, null, null, null, fieldErrors, null);
    }
}
