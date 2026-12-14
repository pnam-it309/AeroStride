package com.example.be.unit.exception;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.infrastructure.config.I18nConfig;
import com.example.be.infrastructure.config.RequestCorrelationFilter;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.infrastructure.exceptions.DuplicateResourceException;
import com.example.be.infrastructure.exceptions.ErrorCode;
import com.example.be.infrastructure.exceptions.ErrorSeverity;
import com.example.be.infrastructure.exceptions.GlobalExceptionHandler;
import com.example.be.infrastructure.exceptions.ResourceNotFoundException;
import com.example.be.infrastructure.exceptions.SystemException;
import com.example.be.infrastructure.exceptions.ValidationException;
import com.example.be.infrastructure.exceptions.support.DefaultErrorResponseFactory;
import com.example.be.infrastructure.exceptions.support.ErrorLogContext;
import com.example.be.infrastructure.exceptions.support.ErrorLogger;
import com.example.be.infrastructure.exceptions.support.ErrorMessageResolver;
import com.example.be.infrastructure.exceptions.support.ErrorResponseFactory;
import com.example.be.infrastructure.exceptions.support.I18nErrorMessageResolver;
import com.example.be.infrastructure.exceptions.support.MdcTraceIdProvider;
import com.example.be.infrastructure.exceptions.support.TraceIdProvider;
import com.example.be.infrastructure.security.exception.CustomAccessDeniedHandler;
import com.example.be.infrastructure.security.exception.CustomAuthenticationEntryPoint;
import com.example.be.infrastructure.security.exception.SecurityErrorResponseWriter;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InsufficientAuthenticationException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerI18nTest {

    private final List<ErrorLogContext> capturedLogs = new ArrayList<>();
    private GlobalExceptionHandler handler;
    private ErrorMessageResolver messageResolver;
    private ErrorResponseFactory responseFactory;
    private TraceIdProvider traceIdProvider;
    private ErrorLogger capturingLogger;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        capturedLogs.clear();
        messageResolver = new I18nErrorMessageResolver(new I18nConfig().messageSource());
        responseFactory = new DefaultErrorResponseFactory();
        traceIdProvider = new MdcTraceIdProvider();
        capturingLogger = capturedLogs::add;
        handler = new GlobalExceptionHandler(messageResolver, capturingLogger, responseFactory, traceIdProvider);
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void badCredentials_resolvesLocalizedViAndEnMessages_andPropagatesTraceId() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        request.addHeader(RequestCorrelationFilter.REQUEST_ID_HEADER, "trace-auth-001");

        LocaleContextHolder.setLocale(Locale.forLanguageTag("vi"));
        ResponseEntity<ApiResponse<Object>> viResponse = handler.handleBadCredentialsException(
                new BadCredentialsException("Bad credentials"), request);

        assertEquals(HttpStatus.UNAUTHORIZED, viResponse.getStatusCode());
        assertEquals("trace-auth-001", viResponse.getHeaders().getFirst(RequestCorrelationFilter.REQUEST_ID_HEADER));
        assertEquals("trace-auth-001", viResponse.getBody().getTraceId());
        assertEquals(ErrorCode.WRONG_PASSWORD.getCode(), viResponse.getBody().getCode());
        assertEquals("Mật khẩu không chính xác. Vui lòng kiểm tra lại.", viResponse.getBody().getMessage());

        LocaleContextHolder.setLocale(Locale.ENGLISH);
        ResponseEntity<ApiResponse<Object>> enResponse = handler.handleBadCredentialsException(
                new BadCredentialsException("Bad credentials"), request);

        assertEquals("Incorrect password. Please check and try again.", enResponse.getBody().getMessage());
        assertEquals(2, capturedLogs.size());
        assertEquals("trace-auth-001", capturedLogs.get(0).getTraceId());
        assertEquals("POST", capturedLogs.get(0).getHttpMethod());
    }

    @Test
    void systemException_masksInternalMessageForClient_butLogsTechnicalDetailAndCause() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/admin/orders");
        request.addHeader(RequestCorrelationFilter.REQUEST_ID_HEADER, "trace-sys-500");

        RuntimeException rootCause = new IllegalStateException("MySQL connection refused at 10.0.0.5");
        SystemException ex = new SystemException("Internal DB failure: 10.0.0.5", rootCause);

        ResponseEntity<ApiResponse<Object>> response = handler.handleApplicationException(ex, request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals(ErrorCode.SYSTEM_INTERNAL.getCode(), response.getBody().getCode());
        assertEquals(ErrorSeverity.FATAL, response.getBody().getSeverity());
        assertEquals("A system error occurred. Please try again later.", response.getBody().getMessage());
        assertFalse(response.getBody().getMessage().contains("10.0.0.5"));

        assertEquals(1, capturedLogs.size());
        ErrorLogContext logged = capturedLogs.get(0);
        assertEquals("trace-sys-500", logged.getTraceId());
        assertTrue(logged.getTechnicalDetail().contains("10.0.0.5"));
        assertNotNull(logged.getCause());
    }

    @Test
    void domainExceptions_handledUniformlyViaBaseApplicationException() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/admin/products");

        ResponseEntity<ApiResponse<Object>> notFound = handler.handleApplicationException(
                new ResourceNotFoundException("error.not_found"), request);
        assertEquals(HttpStatus.NOT_FOUND, notFound.getStatusCode());
        assertEquals("Requested resource was not found.", notFound.getBody().getMessage());

        ResponseEntity<ApiResponse<Object>> duplicate = handler.handleApplicationException(
                new DuplicateResourceException("SKU already exists"), request);
        assertEquals(HttpStatus.CONFLICT, duplicate.getStatusCode());
        assertEquals("SKU already exists", duplicate.getBody().getMessage());

        ResponseEntity<ApiResponse<Object>> validation = handler.handleApplicationException(
                new ValidationException("error.validation_failed", Map.of("email", "Invalid email")), request);
        assertEquals(HttpStatus.BAD_REQUEST, validation.getStatusCode());
        assertEquals("Invalid email", validation.getBody().getFieldErrors().get("email"));

        ResponseEntity<ApiResponse<Object>> businessByCode = handler.handleApplicationException(
                new BusinessException(ErrorCode.RATE_LIMIT), request);
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, businessByCode.getStatusCode());
        assertEquals("Too many requests. Please wait a moment and try again.", businessByCode.getBody().getMessage());
    }

    @Test
    void securityHandlers_writeLocalizedJsonApiResponseWithTraceId() throws Exception {
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        SecurityErrorResponseWriter writer = new SecurityErrorResponseWriter(
                objectMapper, messageResolver, capturingLogger, responseFactory, traceIdProvider);
        CustomAuthenticationEntryPoint entryPoint = new CustomAuthenticationEntryPoint(writer);
        MockHttpServletRequest authReq = new MockHttpServletRequest("GET", "/api/v1/admin/dashboard");
        authReq.addHeader(RequestCorrelationFilter.REQUEST_ID_HEADER, "trace-401");
        MockHttpServletResponse authResp = new MockHttpServletResponse();

        entryPoint.commence(authReq, authResp, new InsufficientAuthenticationException("Full authentication required"));

        assertEquals(401, authResp.getStatus());
        assertEquals("trace-401", authResp.getHeader(RequestCorrelationFilter.REQUEST_ID_HEADER));
        ApiResponse<?> authBody = objectMapper.readValue(authResp.getContentAsString(), ApiResponse.class);
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), authBody.getCode());
        assertEquals("Please sign in to continue.", authBody.getMessage());
        assertEquals("trace-401", authBody.getTraceId());

        CustomAccessDeniedHandler deniedHandler = new CustomAccessDeniedHandler(writer);
        MockHttpServletRequest deniedReq = new MockHttpServletRequest("DELETE", "/api/v1/admin/users/1");
        deniedReq.addHeader(RequestCorrelationFilter.REQUEST_ID_HEADER, "trace-403");
        MockHttpServletResponse deniedResp = new MockHttpServletResponse();

        deniedHandler.handle(deniedReq, deniedResp, new AccessDeniedException("Forbidden"));

        assertEquals(403, deniedResp.getStatus());
        ApiResponse<?> deniedBody = objectMapper.readValue(deniedResp.getContentAsString(), ApiResponse.class);
        assertEquals(ErrorCode.FORBIDDEN.getCode(), deniedBody.getCode());
        assertEquals("You do not have permission to access this resource.", deniedBody.getMessage());
        assertEquals("trace-403", deniedBody.getTraceId());
    }
}
