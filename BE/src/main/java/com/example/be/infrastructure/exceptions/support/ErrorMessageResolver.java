package com.example.be.infrastructure.exceptions.support;

import com.example.be.infrastructure.exceptions.ErrorCode;

/**
 * Resolves localized user-facing messages from i18n bundles using the active request locale (SRP/ISP).
 */
public interface ErrorMessageResolver {
    String resolve(ErrorCode errorCode, Object... args);

    String resolveKey(String messageKey, String fallbackMessage, Object... args);

    String resolveForClient(ErrorCode errorCode, String rawMessage, Object... args);
}
