package com.example.be.infrastructure.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Propagates or generates an X-Request-Id correlation ID for every HTTP request,
 * storing it in SLF4J MDC so all downstream logs and error responses share the same traceId.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestCorrelationFilter extends OncePerRequestFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    public static final String MDC_TRACE_ID_KEY = "traceId";
    public static final String MDC_METHOD_KEY = "httpMethod";
    public static final String MDC_PATH_KEY = "requestPath";
    private static final int MAX_HEADER_LENGTH = 64;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String traceId = resolveTraceId(request);
        MDC.put(MDC_TRACE_ID_KEY, traceId);
        MDC.put(MDC_METHOD_KEY, request.getMethod());
        MDC.put(MDC_PATH_KEY, request.getRequestURI());
        response.setHeader(REQUEST_ID_HEADER, traceId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_TRACE_ID_KEY);
            MDC.remove(MDC_METHOD_KEY);
            MDC.remove(MDC_PATH_KEY);
        }
    }

    private String resolveTraceId(HttpServletRequest request) {
        String incoming = request.getHeader(REQUEST_ID_HEADER);
        if (incoming != null) {
            String sanitized = incoming.replaceAll("[^a-zA-Z0-9._-]", "");
            if (!sanitized.isBlank() && sanitized.length() <= MAX_HEADER_LENGTH) {
                return sanitized;
            }
        }
        return UUID.randomUUID().toString();
    }
}
