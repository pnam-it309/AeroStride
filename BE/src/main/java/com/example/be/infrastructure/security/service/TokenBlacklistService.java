package com.example.be.infrastructure.security.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class TokenBlacklistService {

    public static final int DEFAULT_MAX_FALLBACK_SIZE = 10_000;

    private final StringRedisTemplate redisTemplate;
    private int maxFallbackSize = DEFAULT_MAX_FALLBACK_SIZE;
    private final Map<String, Long> localFallback = new ConcurrentHashMap<>();

    @Autowired
    public TokenBlacklistService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void setMaxFallbackSize(int maxFallbackSize) {
        this.maxFallbackSize = Math.max(1, maxFallbackSize);
    }

    public void blacklistToken(String token, long expirationMs) {
        if (token == null || token.isBlank() || expirationMs <= 0) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(token, "blacklisted", Duration.ofMillis(expirationMs));
        } catch (Exception e) {
            log.error("Redis Connection Failed: Falling back to memory storage.");
            putFallbackWithEviction(token, System.currentTimeMillis() + expirationMs);
        }
    }

    public boolean isBlacklisted(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(token));
        } catch (Exception e) {
            log.warn("Redis Down: Checking in-memory fallback store.");
            Long expiry = localFallback.get(token);
            if (expiry == null) {
                return false;
            }
            if (expiry < System.currentTimeMillis()) {
                localFallback.remove(token, expiry);
                return false;
            }
            return true;
        }
    }

    @Scheduled(fixedDelay = 300_000)
    public void cleanupExpiredEntries() {
        long now = System.currentTimeMillis();
        localFallback.entrySet().removeIf(entry -> entry.getValue() < now);
    }

    public int getLocalFallbackSize() {
        return localFallback.size();
    }

    private void putFallbackWithEviction(String token, long expiresAt) {
        if (localFallback.size() >= maxFallbackSize) {
            cleanupExpiredEntries();
        }
        while (localFallback.size() >= maxFallbackSize && !localFallback.containsKey(token)) {
            String earliestKey = null;
            long earliestExpiry = Long.MAX_VALUE;
            for (Map.Entry<String, Long> entry : localFallback.entrySet()) {
                if (entry.getValue() < earliestExpiry) {
                    earliestExpiry = entry.getValue();
                    earliestKey = entry.getKey();
                }
            }
            if (earliestKey != null) {
                localFallback.remove(earliestKey);
            } else {
                break;
            }
        }
        localFallback.put(token, expiresAt);
    }
}
