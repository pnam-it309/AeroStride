package com.example.be.infrastructure.exceptions.support;

/**
 * Dedicated abstraction for structured error logging (SRP/ISP/DIP).
 */
public interface ErrorLogger {
    void logError(ErrorLogContext context);
}
