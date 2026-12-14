package com.example.be.infrastructure.exceptions;

import org.springframework.http.HttpStatus;

import java.util.Map;

public class BusinessException extends BaseApplicationException {

    public BusinessException(String message) {
        this(message, HttpStatus.BAD_REQUEST);
    }

    public BusinessException(String message, HttpStatus status) {
        super(ErrorCode.BUSINESS_LOGIC, message, status, null, null, null, null, null);
    }

    public BusinessException(String message, Throwable cause) {
        super(ErrorCode.BUSINESS_LOGIC, message, HttpStatus.BAD_REQUEST, null, null, null, null, cause);
    }

    public BusinessException(ErrorCode errorCode, Object... messageArgs) {
        super(errorCode, errorCode.getMessageKey(), null, null, errorCode.getMessageKey(), messageArgs, null, null);
    }

    protected BusinessException(
            ErrorCode errorCode,
            String message,
            HttpStatus statusOverride,
            String customErrorCode,
            Map<String, String> fieldErrors,
            Throwable cause
    ) {
        super(errorCode, message, statusOverride, customErrorCode, null, null, fieldErrors, cause);
    }
}
