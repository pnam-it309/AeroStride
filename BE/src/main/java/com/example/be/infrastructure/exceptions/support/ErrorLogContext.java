package com.example.be.infrastructure.exceptions.support;

import com.example.be.infrastructure.exceptions.ErrorSeverity;
import lombok.Builder;
import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Immutable context snapshot passed to ErrorLogger for consistent structured error logs.
 */
@Getter
@Builder
public class ErrorLogContext {
    private final String traceId;
    private final String errorCode;
    private final HttpStatus status;
    private final ErrorSeverity severity;
    private final String httpMethod;
    private final String requestPath;
    private final String clientMessage;
    private final String technicalDetail;
    private final Map<String, String> fieldErrors;
    private final Throwable cause;
}
