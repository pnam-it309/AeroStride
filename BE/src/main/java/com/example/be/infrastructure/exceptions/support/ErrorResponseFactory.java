package com.example.be.infrastructure.exceptions.support;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.infrastructure.exceptions.ErrorSeverity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

/**
 * Factory abstraction for constructing uniform ApiResponse error payloads and headers (SRP/DIP).
 */
public interface ErrorResponseFactory {
    ApiResponse<Object> createBody(
            HttpStatus status,
            String errorCode,
            String message,
            String path,
            ErrorSeverity severity,
            String traceId,
            Map<String, String> fieldErrors
    );

    ResponseEntity<ApiResponse<Object>> createResponse(
            HttpStatus status,
            String errorCode,
            String message,
            String path,
            ErrorSeverity severity,
            String traceId,
            Map<String, String> fieldErrors
    );
}
