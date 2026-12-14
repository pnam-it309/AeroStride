package com.example.be.infrastructure.security.exception;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.infrastructure.config.RequestCorrelationFilter;
import com.example.be.infrastructure.exceptions.ErrorCode;
import com.example.be.infrastructure.exceptions.support.ErrorLogContext;
import com.example.be.infrastructure.exceptions.support.ErrorLogger;
import com.example.be.infrastructure.exceptions.support.ErrorMessageResolver;
import com.example.be.infrastructure.exceptions.support.ErrorResponseFactory;
import com.example.be.infrastructure.exceptions.support.TraceIdProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Security access-denied handler producing localized, Jackson-serialized ApiResponse errors with traceId and structured logs.
 */
@Component
@RequiredArgsConstructor
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;
    private final ErrorMessageResolver messageResolver;
    private final ErrorLogger errorLogger;
    private final ErrorResponseFactory responseFactory;
    private final TraceIdProvider traceIdProvider;

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException, ServletException {
        ErrorCode errorCode = ErrorCode.FORBIDDEN;
        String traceId = traceIdProvider.getCurrentTraceId(request);
        String clientMessage = messageResolver.resolve(errorCode);
        String path = request.getRequestURI();

        errorLogger.logError(ErrorLogContext.builder()
                .traceId(traceId)
                .errorCode(errorCode.getCode())
                .status(errorCode.getHttpStatus())
                .severity(errorCode.getSeverity())
                .httpMethod(request.getMethod())
                .requestPath(path)
                .clientMessage(clientMessage)
                .technicalDetail(accessDeniedException != null ? accessDeniedException.getMessage() : null)
                .cause(accessDeniedException)
                .build());

        ApiResponse<Object> body = responseFactory.createBody(
                errorCode.getHttpStatus(),
                errorCode.getCode(),
                clientMessage,
                path,
                errorCode.getSeverity(),
                traceId,
                null
        );

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader(RequestCorrelationFilter.REQUEST_ID_HEADER, traceId);
        objectMapper.writeValue(response.getWriter(), body);
    }
}
