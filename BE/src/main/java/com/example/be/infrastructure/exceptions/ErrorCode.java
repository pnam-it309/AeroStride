package com.example.be.infrastructure.exceptions;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * Single Source of Truth for backend error codes, HTTP statuses, severities, and i18n message keys.
 * Eliminates hardcoded error code strings and hardcoded English/Vietnamese text across handlers.
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // Authentication & Authorization
    UNAUTHORIZED("ERR_UNAUTHORIZED", HttpStatus.UNAUTHORIZED, ErrorSeverity.RECOVERABLE, "error.unauthorized", false),
    USER_NOT_FOUND("ERR_USER_NOT_FOUND", HttpStatus.UNAUTHORIZED, ErrorSeverity.RECOVERABLE, "error.user_not_found", false),
    WRONG_PASSWORD("ERR_WRONG_PASSWORD", HttpStatus.UNAUTHORIZED, ErrorSeverity.RECOVERABLE, "error.wrong_password", false),
    FORBIDDEN("ERR_FORBIDDEN", HttpStatus.FORBIDDEN, ErrorSeverity.RECOVERABLE, "error.forbidden", false),

    // Validation & Request Format
    INVALID_ARGUMENT("ERR_INVALID_ARGUMENT", HttpStatus.BAD_REQUEST, ErrorSeverity.RECOVERABLE, "error.invalid_argument", true),
    VALIDATION_BAD_REQUEST("ERR_VAL_BAD_REQUEST", HttpStatus.BAD_REQUEST, ErrorSeverity.SYNTAX, "error.validation_failed", true),
    VALIDATION_INVALID_PARAMS("ERR_VAL_INVALID_PARAMS", HttpStatus.BAD_REQUEST, ErrorSeverity.SYNTAX, "error.validation_failed", true),
    JSON_PARSE("ERR_JSON_PARSE", HttpStatus.BAD_REQUEST, ErrorSeverity.SYNTAX, "error.json_parse", false),
    MISSING_PARAMETER("ERR_MISSING_PARAMETER", HttpStatus.BAD_REQUEST, ErrorSeverity.SYNTAX, "error.missing_parameter", false),
    TYPE_MISMATCH("ERR_TYPE_MISMATCH", HttpStatus.BAD_REQUEST, ErrorSeverity.SYNTAX, "error.type_mismatch", false),
    METHOD_NOT_ALLOWED("ERR_METHOD_NOT_ALLOWED", HttpStatus.METHOD_NOT_ALLOWED, ErrorSeverity.SYNTAX, "error.method_not_allowed", false),

    // Business & Domain
    BUSINESS_LOGIC("ERR_BUSINESS_LOGIC", HttpStatus.BAD_REQUEST, ErrorSeverity.RECOVERABLE, "error.business_logic", true),
    NOT_FOUND("ERR_NOT_FOUND", HttpStatus.NOT_FOUND, ErrorSeverity.RECOVERABLE, "error.not_found", true),
    RESOURCE_NOT_FOUND("ERR_RESOURCE_NOT_FOUND", HttpStatus.NOT_FOUND, ErrorSeverity.RECOVERABLE, "error.resource_not_found", false),
    DUPLICATE_RESOURCE("ERR_DUPLICATE_RESOURCE", HttpStatus.CONFLICT, ErrorSeverity.RECOVERABLE, "error.duplicate_resource", true),
    RATE_LIMIT("ERR_RATE_LIMIT", HttpStatus.TOO_MANY_REQUESTS, ErrorSeverity.RECOVERABLE, "error.rate_limit", true),

    // Infrastructure & System (never expose raw internal stack/message to clients)
    EMAIL_PROCESSING("ERR_EMAIL_PROCESSING", HttpStatus.INTERNAL_SERVER_ERROR, ErrorSeverity.RUNTIME, "error.email_processing", false),
    EXCEL_PROCESSING("ERR_EXCEL_PROCESSING", HttpStatus.INTERNAL_SERVER_ERROR, ErrorSeverity.RUNTIME, "error.excel_processing", true),
    STORAGE_PROCESSING("ERR_STORAGE_PROCESSING", HttpStatus.INTERNAL_SERVER_ERROR, ErrorSeverity.RUNTIME, "error.storage_processing", false),
    SYSTEM_INTERNAL("ERR_SYSTEM_INTERNAL", HttpStatus.INTERNAL_SERVER_ERROR, ErrorSeverity.FATAL, "error.system_internal", false),
    INTERNAL_SERVER("ERR_INTERNAL_SERVER", HttpStatus.INTERNAL_SERVER_ERROR, ErrorSeverity.RUNTIME, "error.internal_server", false),
    UNKNOWN("ERR_UNKNOWN", HttpStatus.INTERNAL_SERVER_ERROR, ErrorSeverity.RUNTIME, "error.unknown", false);

    private final String code;
    private final HttpStatus httpStatus;
    private final ErrorSeverity severity;
    private final String messageKey;
    private final boolean exposeRawMessage;
}
