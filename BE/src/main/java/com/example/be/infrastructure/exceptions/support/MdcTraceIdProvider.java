package com.example.be.infrastructure.exceptions.support;

import com.example.be.infrastructure.config.RequestCorrelationFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Resolves traceId from SLF4J MDC, falling back to X-Request-Id header or a fresh UUID.
 */
@Component
public class MdcTraceIdProvider implements TraceIdProvider {

    @Override
    public String getCurrentTraceId(HttpServletRequest request) {
        String mdcTraceId = MDC.get(RequestCorrelationFilter.MDC_TRACE_ID_KEY);
        if (mdcTraceId != null && !mdcTraceId.isBlank()) {
            return mdcTraceId;
        }
        if (request != null) {
            String headerTraceId = request.getHeader(RequestCorrelationFilter.REQUEST_ID_HEADER);
            if (headerTraceId != null && !headerTraceId.isBlank()) {
                return headerTraceId.replaceAll("[^a-zA-Z0-9._-]", "");
            }
        }
        return UUID.randomUUID().toString();
    }
}
