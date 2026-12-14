package com.example.be.infrastructure.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.Collections;
import java.util.Map;

/**
 * Base contract for all AeroStride domain and infrastructure exceptions (Liskov Substitution Principle).
 * Carries structured metadata (ErrorCode, HttpStatus, ErrorSeverity, i18n messageKey/args, fieldErrors)
 * so GlobalExceptionHandler can handle all subclasses uniformly without per-class boilerplate (OCP).
 */
@Getter
public abstract class BaseApplicationException extends RuntimeException {

    private final ErrorCode errorCodeEnum;
    private final String errorCode;
    private final HttpStatus status;
    private final ErrorSeverity severity;
    private final String messageKey;
    private final transient Object[] messageArgs;
    private final transient Map<String, String> fieldErrors;

    protected BaseApplicationException(
            ErrorCode errorCodeEnum,
            String message,
            HttpStatus statusOverride,
            String customErrorCode,
            String messageKey,
            Object[] messageArgs,
            Map<String, String> fieldErrors,
            Throwable cause
    ) {
        super(message, cause);
        ErrorCode resolved = errorCodeEnum != null ? errorCodeEnum : ErrorCode.UNKNOWN;
        this.errorCodeEnum = resolved;
        this.errorCode = (customErrorCode != null && !customErrorCode.isBlank()) ? customErrorCode : resolved.getCode();
        this.status = statusOverride != null ? statusOverride : resolved.getHttpStatus();
        this.severity = resolved.getSeverity();
        this.messageKey = (messageKey != null && !messageKey.isBlank()) ? messageKey : resolved.getMessageKey();
        this.messageArgs = messageArgs != null ? messageArgs.clone() : new Object[0];
        this.fieldErrors = fieldErrors != null ? Collections.unmodifiableMap(fieldErrors) : Collections.emptyMap();
    }

    public boolean hasExplicitMessageKey() {
        return getMessage() != null && getMessage().equals(this.messageKey);
    }
}
