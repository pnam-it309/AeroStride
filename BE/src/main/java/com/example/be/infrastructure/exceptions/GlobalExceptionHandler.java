package com.example.be.infrastructure.exceptions;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.infrastructure.exceptions.support.ErrorLogContext;
import com.example.be.infrastructure.exceptions.support.ErrorLogger;
import com.example.be.infrastructure.exceptions.support.ErrorMessageResolver;
import com.example.be.infrastructure.exceptions.support.ErrorResponseFactory;
import com.example.be.infrastructure.exceptions.support.TraceIdProvider;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Centralized REST exception handler following SOLID principles:
 * - SRP: delegates i18n message lookup, structured logging, traceId extraction, and response building.
 * - OCP/LSP: handles all BaseApplicationException subclasses through one unified handler.
 * - DIP: depends only on abstractions injected via constructor.
 */
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final ErrorMessageResolver messageResolver;
    private final ErrorLogger errorLogger;
    private final ErrorResponseFactory responseFactory;
    private final TraceIdProvider traceIdProvider;

    @ExceptionHandler(BaseApplicationException.class)
    public ResponseEntity<ApiResponse<Object>> handleApplicationException(
            BaseApplicationException e,
            HttpServletRequest request
    ) {
        ErrorCode errorCode = e.getErrorCodeEnum();
        String clientMessage = e.hasExplicitMessageKey()
                ? messageResolver.resolveKey(e.getMessageKey(), e.getMessage(), e.getMessageArgs())
                : messageResolver.resolveForClient(errorCode, e.getMessage(), e.getMessageArgs());

        return handleError(
                request,
                e.getStatus(),
                e.getErrorCode(),
                e.getSeverity(),
                clientMessage,
                e.getMessage(),
                e.getFieldErrors(),
                e
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Object>> handleIllegalArgumentException(
            IllegalArgumentException e,
            HttpServletRequest request
    ) {
        return handleWithCode(ErrorCode.INVALID_ARGUMENT, e.getMessage(), e, request);
    }

    @ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleUsernameNotFoundException(
            UsernameNotFoundException e,
            HttpServletRequest request
    ) {
        return handleWithCode(ErrorCode.USER_NOT_FOUND, null, e, request);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Object>> handleBadCredentialsException(
            BadCredentialsException e,
            HttpServletRequest request
    ) {
        return handleWithCode(ErrorCode.WRONG_PASSWORD, null, e, request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Object>> handleAccessDeniedException(
            AccessDeniedException e,
            HttpServletRequest request
    ) {
        return handleWithCode(ErrorCode.FORBIDDEN, null, e, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Object>> handleHttpMessageNotReadableException(
            HttpMessageNotReadableException e,
            HttpServletRequest request
    ) {
        return handleWithCode(ErrorCode.JSON_PARSE, null, e, request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Object>> handleMissingParameterException(
            MissingServletRequestParameterException e,
            HttpServletRequest request
    ) {
        String clientMessage = messageResolver.resolve(ErrorCode.MISSING_PARAMETER, e.getParameterName());
        return handleError(
                request,
                ErrorCode.MISSING_PARAMETER.getHttpStatus(),
                ErrorCode.MISSING_PARAMETER.getCode(),
                ErrorCode.MISSING_PARAMETER.getSeverity(),
                clientMessage,
                e.getMessage(),
                null,
                e
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Object>> handleTypeMismatchException(
            MethodArgumentTypeMismatchException e,
            HttpServletRequest request
    ) {
        String receivedValue = e.getValue() != null ? String.valueOf(e.getValue()) : "null";
        String clientMessage = messageResolver.resolve(ErrorCode.TYPE_MISMATCH, e.getName(), receivedValue);
        return handleError(
                request,
                ErrorCode.TYPE_MISMATCH.getHttpStatus(),
                ErrorCode.TYPE_MISMATCH.getCode(),
                ErrorCode.TYPE_MISMATCH.getSeverity(),
                clientMessage,
                e.getMessage(),
                null,
                e
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Object>> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException e,
            HttpServletRequest request
    ) {
        Map<String, String> fieldErrors = extractFieldErrors(e);
        String summaryMessage = fieldErrors.values().stream()
                .distinct()
                .collect(Collectors.joining(", "));
        if (summaryMessage.isBlank()) {
            summaryMessage = messageResolver.resolve(ErrorCode.VALIDATION_INVALID_PARAMS);
        }

        return handleError(
                request,
                ErrorCode.VALIDATION_INVALID_PARAMS.getHttpStatus(),
                ErrorCode.VALIDATION_INVALID_PARAMS.getCode(),
                ErrorCode.VALIDATION_INVALID_PARAMS.getSeverity(),
                summaryMessage,
                summaryMessage,
                fieldErrors,
                e
        );
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleNoResourceFoundException(
            NoResourceFoundException e,
            HttpServletRequest request
    ) {
        String clientMessage = messageResolver.resolve(ErrorCode.RESOURCE_NOT_FOUND, e.getResourcePath());
        return handleError(
                request,
                ErrorCode.RESOURCE_NOT_FOUND.getHttpStatus(),
                ErrorCode.RESOURCE_NOT_FOUND.getCode(),
                ErrorCode.RESOURCE_NOT_FOUND.getSeverity(),
                clientMessage,
                e.getResourcePath(),
                null,
                e
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Object>> handleMethodNotSupportedException(
            HttpRequestMethodNotSupportedException e,
            HttpServletRequest request
    ) {
        return handleWithCode(ErrorCode.METHOD_NOT_ALLOWED, null, e, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleGeneralException(Exception e, HttpServletRequest request) {
        return handleWithCode(ErrorCode.INTERNAL_SERVER, null, e, request);
    }

    private ResponseEntity<ApiResponse<Object>> handleWithCode(
            ErrorCode errorCode,
            String rawMessage,
            Throwable cause,
            HttpServletRequest request
    ) {
        String clientMessage = messageResolver.resolveForClient(errorCode, rawMessage);
        return handleError(
                request,
                errorCode.getHttpStatus(),
                errorCode.getCode(),
                errorCode.getSeverity(),
                clientMessage,
                cause != null ? cause.getMessage() : rawMessage,
                null,
                cause
        );
    }

    private ResponseEntity<ApiResponse<Object>> handleError(
            HttpServletRequest request,
            HttpStatus status,
            String errorCode,
            ErrorSeverity severity,
            String clientMessage,
            String technicalDetail,
            Map<String, String> fieldErrors,
            Throwable cause
    ) {
        String traceId = traceIdProvider.getCurrentTraceId(request);
        String method = request != null ? request.getMethod() : "N/A";
        String path = request != null ? request.getRequestURI() : "N/A";

        errorLogger.logError(ErrorLogContext.builder()
                .traceId(traceId)
                .errorCode(errorCode)
                .status(status)
                .severity(severity)
                .httpMethod(method)
                .requestPath(path)
                .clientMessage(clientMessage)
                .technicalDetail(technicalDetail)
                .fieldErrors(fieldErrors)
                .cause(cause)
                .build());

        return responseFactory.createResponse(status, errorCode, clientMessage, path, severity, traceId, fieldErrors);
    }

    private Map<String, String> extractFieldErrors(MethodArgumentNotValidException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : e.getBindingResult().getFieldErrors()) {
            String field = fieldError.getField();
            String rawDefault = fieldError.getDefaultMessage();
            String resolved = messageResolver.resolveKey(rawDefault, rawDefault);
            errors.putIfAbsent(field, resolved);
        }
        return errors;
    }
}
