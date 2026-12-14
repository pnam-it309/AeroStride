package com.example.be.infrastructure.exceptions.support;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.infrastructure.config.RequestCorrelationFilter;
import com.example.be.infrastructure.exceptions.ErrorSeverity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Default builder for consistent ApiResponse error bodies with X-Request-Id header propagation.
 */
@Component
public class DefaultErrorResponseFactory implements ErrorResponseFactory {

    @Override
    public ApiResponse<Object> createBody(
            HttpStatus status,
            String errorCode,
            String message,
            String path,
            ErrorSeverity severity,
            String traceId,
            Map<String, String> fieldErrors
    ) {
        HttpStatus safeStatus = status != null ? status : HttpStatus.INTERNAL_SERVER_ERROR;
        return ApiResponse.error(safeStatus.value(), errorCode, message, path, severity, traceId, fieldErrors);
    }

    @Override
    public ResponseEntity<ApiResponse<Object>> createResponse(
            HttpStatus status,
            String errorCode,
            String message,
            String path,
            ErrorSeverity severity,
            String traceId,
            Map<String, String> fieldErrors
    ) {
        HttpStatus safeStatus = status != null ? status : HttpStatus.INTERNAL_SERVER_ERROR;
        ApiResponse<Object> body = createBody(safeStatus, errorCode, message, path, severity, traceId, fieldErrors);
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(safeStatus);
        if (traceId != null && !traceId.isBlank()) {
            builder.header(RequestCorrelationFilter.REQUEST_ID_HEADER, traceId);
        }
        return builder.body(body);
    }
}
