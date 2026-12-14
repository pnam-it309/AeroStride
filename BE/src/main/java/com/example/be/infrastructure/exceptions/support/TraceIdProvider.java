package com.example.be.infrastructure.exceptions.support;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Provides the active correlation/trace ID for error responses and structured logs (ISP/DIP).
 */
public interface TraceIdProvider {
    String getCurrentTraceId(HttpServletRequest request);
}
