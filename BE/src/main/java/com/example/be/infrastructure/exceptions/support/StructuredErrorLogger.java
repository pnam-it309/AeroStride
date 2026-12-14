package com.example.be.infrastructure.exceptions.support;

import com.example.be.infrastructure.exceptions.ErrorSeverity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Emits clear, machine-parsable structured logs for all API errors:
 * - 5xx / FATAL / RUNTIME errors log at ERROR level WITH full stacktrace.
 * - 404 static resource misses log at INFO level to avoid alert fatigue.
 * - Other 4xx client/business errors log at WARN level WITHOUT noisy stacktraces.
 * Always includes traceId, errorCode, status, severity, method, path, principal, exception class, and fieldErrors.
 */
@Component
@Slf4j
public class StructuredErrorLogger implements ErrorLogger {

    private static final String ANONYMOUS_USER = "anonymous";

    @Override
    public void logError(ErrorLogContext context) {
        if (context == null) {
            return;
        }
        HttpStatus status = context.getStatus() != null ? context.getStatus() : HttpStatus.INTERNAL_SERVER_ERROR;
        ErrorSeverity severity = context.getSeverity() != null ? context.getSeverity() : ErrorSeverity.RUNTIME;
        String principal = resolvePrincipal();
        String exceptionType = context.getCause() != null ? context.getCause().getClass().getSimpleName() : "N/A";
        String detail = sanitizeLogValue(resolveDetail(context));
        String fieldSummary = formatFieldErrors(context.getFieldErrors());

        String summary = String.format(
                "[API_ERROR] traceId=%s code=%s status=%d severity=%s method=%s path=%s user=%s exception=%s detail=\"%s\"%s",
                safeValue(context.getTraceId()),
                safeValue(context.getErrorCode()),
                status.value(),
                severity.name(),
                safeValue(context.getHttpMethod()),
                safeValue(context.getRequestPath()),
                principal,
                exceptionType,
                detail,
                fieldSummary
        );

        if (isCritical(status, severity)) {
            if (context.getCause() != null) {
                log.error(summary, context.getCause());
            } else {
                log.error(summary);
            }
            return;
        }

        if (status == HttpStatus.NOT_FOUND && "ERR_RESOURCE_NOT_FOUND".equals(context.getErrorCode())) {
            log.info(summary);
            return;
        }

        log.warn(summary);
    }

    private boolean isCritical(HttpStatus status, ErrorSeverity severity) {
        return status.is5xxServerError()
                || severity == ErrorSeverity.FATAL
                || severity == ErrorSeverity.RUNTIME;
    }

    private String resolvePrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null || auth.getName().isBlank()) {
            return ANONYMOUS_USER;
        }
        return sanitizeLogValue(auth.getName());
    }

    private String resolveDetail(ErrorLogContext context) {
        if (context.getTechnicalDetail() != null && !context.getTechnicalDetail().isBlank()) {
            return context.getTechnicalDetail();
        }
        if (context.getCause() != null && context.getCause().getMessage() != null) {
            return context.getCause().getMessage();
        }
        return context.getClientMessage() != null ? context.getClientMessage() : "";
    }

    private String formatFieldErrors(Map<String, String> fieldErrors) {
        if (fieldErrors == null || fieldErrors.isEmpty()) {
            return "";
        }
        return " fieldErrors=" + sanitizeLogValue(fieldErrors.toString());
    }

    private String safeValue(String value) {
        return (value == null || value.isBlank()) ? "N/A" : sanitizeLogValue(value);
    }

    /**
     * Prevents log forging / CRLF injection and keeps single-line structured format intact.
     */
    private String sanitizeLogValue(String value) {
        if (value == null) {
            return "";
        }
        return value.replace('\r', ' ').replace('\n', ' ').replace('"', '\'');
    }
}
