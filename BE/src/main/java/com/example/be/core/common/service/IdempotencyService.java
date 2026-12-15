package com.example.be.core.common.service;

import com.example.be.core.common.repository.IdempotencyRecordRepository;
import com.example.be.entity.IdempotencyRecord;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Provides Idempotency-Key deduplication for mutating endpoints such as checkout and payment creation.
 * Uses an atomic claim-first (status=102 PROCESSING) record under unique (idempotency_key, scope)
 * to eliminate TOCTOU race conditions on concurrent retries.
 */
@Service
@Slf4j
public class IdempotencyService {

    public static final String HEADER_NAME = "Idempotency-Key";
    public static final String SCOPE_CHECKOUT = "CHECKOUT";
    public static final String SCOPE_PAYMENT_CREATE = "PAYMENT_CREATE";
    public static final long CHECKOUT_TTL_MS = 24L * 60L * 60L * 1000L; // 24 hours
    public static final long PAYMENT_TTL_MS = 30L * 60L * 1000L; // 30 minutes
    private static final int STATUS_PROCESSING = 102;
    private static final long IN_FLIGHT_WAIT_TIMEOUT_MS = 3_000L;
    private static final long IN_FLIGHT_POLL_INTERVAL_MS = 50L;
    private static final long STALE_CLAIM_AGE_MS = 60_000L;
    private static final int MAX_KEY_LENGTH = 128;

    private final IdempotencyRecordRepository repository;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate requiresNewTx;

    @Autowired
    public IdempotencyService(
            IdempotencyRecordRepository repository,
            ObjectMapper objectMapper,
            @Autowired(required = false) PlatformTransactionManager transactionManager
    ) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        if (transactionManager != null) {
            TransactionTemplate tpl = new TransactionTemplate(transactionManager);
            tpl.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            this.requiresNewTx = tpl;
        } else {
            this.requiresNewTx = null;
        }
    }

    public IdempotencyService(IdempotencyRecordRepository repository, ObjectMapper objectMapper) {
        this(repository, objectMapper, null);
    }

    public record ExecutionResult<T>(T body, boolean replayed) {}

    /**
     * Atomically executes {@code action} at most once per (rawKey, scope) within {@code ttlMillis}.
     * Concurrent callers with the same key contend on the unique index; only the winner executes
     * {@code action}, while losers wait briefly for the completed payload and replay it.
     */
    public <T> ExecutionResult<T> executeIdempotent(
            String rawKey,
            String scope,
            Class<T> responseType,
            Supplier<T> action,
            long ttlMillis
    ) {
        String key = normalizeKey(rawKey);
        if (key == null) {
            return new ExecutionResult<>(action.get(), false);
        }

        long effectiveTtl = ttlMillis > 0 ? ttlMillis : CHECKOUT_TTL_MS;
        long now = System.currentTimeMillis();

        // Evict expired entry for this key if present
        runInNewTx(() -> repository.deleteByIdempotencyKeyAndScopeAndExpiresAtBefore(key, scope, now));

        if (tryClaim(key, scope, now, effectiveTtl)) {
            try {
                T result = action.get();
                completeClaim(key, scope, 200, result, effectiveTtl);
                return new ExecutionResult<>(result, false);
            } catch (RuntimeException | Error ex) {
                releaseClaim(key, scope);
                throw ex;
            }
        }

        // Another request already holds or completed this (key, scope)
        Optional<T> replayed = waitForExistingResponse(key, scope, responseType);
        if (replayed.isPresent()) {
            return new ExecutionResult<>(replayed.get(), true);
        }
        throw new BusinessException("Yêu cầu với Idempotency-Key này đang được xử lý, vui lòng thử lại sau giây lát.", HttpStatus.CONFLICT);
    }

    private boolean tryClaim(String key, String scope, long now, long ttlMillis) {
        try {
            runInNewTx(() -> {
                IdempotencyRecord claim = IdempotencyRecord.builder()
                        .id(scope + ":" + key)
                        .idempotencyKey(key)
                        .scope(scope)
                        .responseStatus(STATUS_PROCESSING)
                        .responseBody(null)
                        .createdAt(now)
                        .expiresAt(now + Math.min(ttlMillis, STALE_CLAIM_AGE_MS))
                        .build();
                repository.saveAndFlush(claim);
                return null;
            });
            return true;
        } catch (DataIntegrityViolationException e) {
            return false;
        }
    }

    private void completeClaim(String key, String scope, int status, Object responseBody, long ttlMillis) {
        try {
            long now = System.currentTimeMillis();
            String json = responseBody != null ? objectMapper.writeValueAsString(responseBody) : null;
            runInNewTx(() -> {
                Optional<IdempotencyRecord> existing = repository.findByIdempotencyKeyAndScope(key, scope);
                IdempotencyRecord record = existing.orElseGet(() -> IdempotencyRecord.builder()
                        .id(scope + ":" + key)
                        .idempotencyKey(key)
                        .scope(scope)
                        .createdAt(now)
                        .build());
                record.setResponseStatus(status);
                record.setResponseBody(json);
                record.setExpiresAt(now + ttlMillis);
                repository.saveAndFlush(record);
                return null;
            });
        } catch (Exception e) {
            log.warn("Failed to complete idempotency claim for scope={} key={}: {}", scope, key, e.getMessage());
        }
    }

    private void releaseClaim(String key, String scope) {
        try {
            runInNewTx(() -> {
                repository.deleteByIdempotencyKeyAndScopeAndResponseStatus(key, scope, STATUS_PROCESSING);
                return null;
            });
        } catch (Exception e) {
            log.warn("Failed to release idempotency claim for scope={} key={}: {}", scope, key, e.getMessage());
        }
    }

    private <T> Optional<T> waitForExistingResponse(String key, String scope, Class<T> responseType) {
        long deadline = System.currentTimeMillis() + IN_FLIGHT_WAIT_TIMEOUT_MS;
        while (true) {
            Optional<IdempotencyRecord> existing = repository.findByIdempotencyKeyAndScope(key, scope);
            if (existing.isEmpty()) {
                return Optional.empty();
            }
            IdempotencyRecord record = existing.get();
            if (record.getExpiresAt() != null && record.getExpiresAt() < System.currentTimeMillis()) {
                return Optional.empty();
            }
            if (!Integer.valueOf(STATUS_PROCESSING).equals(record.getResponseStatus())
                    && StringUtils.hasText(record.getResponseBody())) {
                return deserialize(record.getResponseBody(), responseType, scope, key);
            }
            if (System.currentTimeMillis() >= deadline) {
                return Optional.empty();
            }
            try {
                Thread.sleep(IN_FLIGHT_POLL_INTERVAL_MS);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return Optional.empty();
            }
        }
    }

    @Transactional(readOnly = true)
    public <T> Optional<T> findCachedResponse(String rawKey, String scope, Class<T> responseType) {
        String key = normalizeKey(rawKey);
        if (key == null) {
            return Optional.empty();
        }
        Optional<IdempotencyRecord> existing = repository.findByIdempotencyKeyAndScope(key, scope);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        IdempotencyRecord record = existing.get();
        if (record.getExpiresAt() != null && record.getExpiresAt() < System.currentTimeMillis()) {
            return Optional.empty();
        }
        if (Integer.valueOf(STATUS_PROCESSING).equals(record.getResponseStatus())
                || !StringUtils.hasText(record.getResponseBody())) {
            return Optional.empty();
        }
        return deserialize(record.getResponseBody(), responseType, scope, key);
    }

    @Transactional
    public void saveResponse(String rawKey, String scope, int status, Object responseBody, long ttlMillis) {
        String key = normalizeKey(rawKey);
        if (key == null || responseBody == null) {
            return;
        }
        try {
            long now = System.currentTimeMillis();
            String json = objectMapper.writeValueAsString(responseBody);
            String compositeId = scope + ":" + key;
            IdempotencyRecord record = IdempotencyRecord.builder()
                    .id(compositeId)
                    .idempotencyKey(key)
                    .scope(scope)
                    .responseStatus(status)
                    .responseBody(json)
                    .createdAt(now)
                    .expiresAt(now + (ttlMillis > 0 ? ttlMillis : CHECKOUT_TTL_MS))
                    .build();
            repository.save(record);
        } catch (DataIntegrityViolationException e) {
            log.debug("Concurrent idempotency record write ignored for scope={} key={}", scope, key);
        } catch (Exception e) {
            log.warn("Failed to persist idempotency record for scope={} key={}: {}", scope, key, e.getMessage());
        }
    }

    private <T> Optional<T> deserialize(String json, Class<T> responseType, String scope, String key) {
        try {
            return Optional.of(objectMapper.readValue(json, responseType));
        } catch (Exception e) {
            log.warn("Failed to deserialize cached idempotency response for scope={} key={}: {}", scope, key, e.getMessage());
            return Optional.empty();
        }
    }

    private <R> R runInNewTx(Supplier<R> work) {
        if (requiresNewTx != null) {
            return requiresNewTx.execute(status -> work.get());
        }
        return work.get();
    }

    /**
     * Derives a caller-isolated scope (<= 64 chars) so two different principals using the same
     * Idempotency-Key cannot read each other's cached response or PII.
     */
    public static String scopedKey(String baseScope, String principal) {
        if (!StringUtils.hasText(principal)) {
            return baseScope + ":GUEST";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(principal.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
            String shortHash = HexFormat.of().formatHex(hash).substring(0, 16);
            return baseScope + ":" + shortHash;
        } catch (NoSuchAlgorithmException e) {
            return baseScope + ":USER";
        }
    }

    @Scheduled(fixedDelay = 3_600_000L, initialDelay = 300_000L)
    @Transactional
    public long purgeExpired() {
        long deleted = repository.deleteByExpiresAtBefore(System.currentTimeMillis());
        if (deleted > 0) {
            log.info("Purged {} expired idempotency records", deleted);
        }
        return deleted;
    }

    private String normalizeKey(String rawKey) {
        if (!StringUtils.hasText(rawKey)) {
            return null;
        }
        String trimmed = rawKey.trim();
        return trimmed.length() > MAX_KEY_LENGTH ? trimmed.substring(0, MAX_KEY_LENGTH) : trimmed;
    }
}
