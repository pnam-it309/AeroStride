package com.example.be.infrastructure.config.ratelimit;

import com.example.be.infrastructure.exceptions.RateLimitException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
public class RateLimiterAspect {

    private static final int MAX_FALLBACK_ENTRIES = 10_000;

    private final StringRedisTemplate redisTemplate;
    private final Map<String, FallbackWindow> localFallback = new ConcurrentHashMap<>();

    private record FallbackWindow(long expiresAtMs, AtomicInteger count) {}

    @Before("@annotation(rateLimit)")
    public void checkRateLimit(RateLimit rateLimit) {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return;
        }

        HttpServletRequest request = attributes.getRequest();

        // Use the rightmost X-Forwarded-For entry added by the trusted reverse proxy (not the spoofable leftmost value)
        String xff = request.getHeader("X-Forwarded-For");
        String ip;
        if (xff == null || xff.isBlank() || "unknown".equalsIgnoreCase(xff)) {
            ip = request.getRemoteAddr();
        } else {
            String[] parts = xff.split(",");
            String rightmost = parts[parts.length - 1].trim();
            ip = (rightmost.isEmpty() || "unknown".equalsIgnoreCase(rightmost)) ? request.getRemoteAddr() : rightmost;
        }

        String uri = request.getRequestURI();
        String method = request.getMethod();

        // Key format: rate_limit:IP:METHOD:URI
        String key = String.format("rate_limit:%s:%s:%s", ip, method, uri);

        try {
            Long currentCount = redisTemplate.opsForValue().increment(key);

            if (currentCount != null && currentCount == 1) {
                // Set TTL on the first request of the window
                redisTemplate.expire(key, rateLimit.windowSeconds(), TimeUnit.SECONDS);
            }

            if (currentCount != null && currentCount > rateLimit.limit()) {
                log.warn("Rate limit exceeded! IP: {}, Method: {}, URI: {}, Limit: {}/{}s",
                        ip, method, uri, rateLimit.limit(), rateLimit.windowSeconds());
                throw new RateLimitException("Bạn đang thực hiện yêu cầu quá nhanh. Vui lòng thử lại sau vài phút.");
            }
        } catch (RateLimitException be) {
            throw be;
        } catch (Exception e) {
            // Fallback to bounded in-memory limiter when Redis is unreachable so brute-force protection stays active.
            log.warn("Redis unavailable for rate limiting ({}). Falling back to local in-memory limiter.", e.getMessage());
            enforceLocalFallback(key, rateLimit, ip, method, uri);
        }
    }

    private void enforceLocalFallback(String key, RateLimit rateLimit, String ip, String method, String uri) {
        long now = System.currentTimeMillis();
        long windowMs = rateLimit.windowSeconds() * 1000L;
        if (localFallback.size() > MAX_FALLBACK_ENTRIES) {
            localFallback.entrySet().removeIf(entry -> entry.getValue().expiresAtMs() <= now);
        }
        FallbackWindow window = localFallback.compute(key, (k, existing) -> {
            if (existing == null || existing.expiresAtMs() <= now) {
                return new FallbackWindow(now + windowMs, new AtomicInteger(1));
            }
            existing.count().incrementAndGet();
            return existing;
        });
        if (window.count().get() > rateLimit.limit()) {
            log.warn("Local fallback rate limit exceeded! IP: {}, Method: {}, URI: {}, Limit: {}/{}s",
                    ip, method, uri, rateLimit.limit(), rateLimit.windowSeconds());
            throw new RateLimitException("Bạn đang thực hiện yêu cầu quá nhanh. Vui lòng thử lại sau vài phút.");
        }
    }
}
