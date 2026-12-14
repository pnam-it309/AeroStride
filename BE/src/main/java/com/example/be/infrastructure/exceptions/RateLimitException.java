package com.example.be.infrastructure.exceptions;

import org.springframework.http.HttpStatus;

public class RateLimitException extends BusinessException {

    public RateLimitException(String message) {
        super(ErrorCode.RATE_LIMIT, message, HttpStatus.TOO_MANY_REQUESTS, null, null, null);
    }
}
