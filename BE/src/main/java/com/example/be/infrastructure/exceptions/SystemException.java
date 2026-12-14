package com.example.be.infrastructure.exceptions;

import org.springframework.http.HttpStatus;

/**
 * Thrown for internal system failures that should not leak details to the client
 * but require critical structured logging with stacktrace.
 */
public class SystemException extends BaseApplicationException {

    public SystemException(String message) {
        this(message, ErrorCode.SYSTEM_INTERNAL.getCode(), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    public SystemException(String message, Throwable cause) {
        super(ErrorCode.SYSTEM_INTERNAL, message, HttpStatus.INTERNAL_SERVER_ERROR, null, null, null, null, cause);
    }

    public SystemException(String message, String errorCode, HttpStatus status) {
        super(ErrorCode.SYSTEM_INTERNAL, message, status, errorCode, null, null, null, null);
    }
}
