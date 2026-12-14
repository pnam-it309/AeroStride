package com.example.be.core.common.service;

import com.example.be.core.common.repository.IdempotencyRecordRepository;
import com.example.be.entity.IdempotencyRecord;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Provides Idempotency-Key deduplication for mutating endpoints such as checkout and payment creation.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class IdempotencyService {

    public static final String HEADER_NAME = "Idempotency-Key";
    public static final String SCOPE_CHECKOUT = "CHECKOUT";
    public static final String SCOPE_PAYMENT_CREATE = "PAYMENT_CREATE";
    public static final long CHECKOUT_TTL_MS = 24L * 60L * 60L * 1000L; // 24 hours
    public static final long PAYMENT_TTL_MS = 30L * 60L * 1000L; // 30 minutes
    private static final int MAX_KEY_LENGTH = 128;

    private final IdempotencyRecordRepository repository;
    private final ObjectMapper objectMapper;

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
        if (!StringUtils.hasText(record.getResponseBody())) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(record.getResponseBody(), responseType));
        } catch (Exception e) {
            log.warn("Failed to deserialize cached idempotency response for scope={} key={}: {}", scope, key, e.getMessage());
            return Optional.empty();
        }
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
