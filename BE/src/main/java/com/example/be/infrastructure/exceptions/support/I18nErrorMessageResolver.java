package com.example.be.infrastructure.exceptions.support;

import com.example.be.infrastructure.config.I18nConfig;
import com.example.be.infrastructure.exceptions.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Spring MessageSource-backed i18n resolver.
 * Supports both message keys (e.g. "error.not_found") and domain-specific runtime messages
 * while preventing raw internal exceptions from leaking to clients when ErrorCode.exposeRawMessage is false.
 */
@Component
@RequiredArgsConstructor
public class I18nErrorMessageResolver implements ErrorMessageResolver {

    private final MessageSource messageSource;

    @Override
    public String resolve(ErrorCode errorCode, Object... args) {
        ErrorCode safeCode = errorCode != null ? errorCode : ErrorCode.UNKNOWN;
        return resolveKey(safeCode.getMessageKey(), safeCode.getCode(), args);
    }

    @Override
    public String resolveKey(String messageKey, String fallbackMessage, Object... args) {
        if (messageKey == null || messageKey.isBlank()) {
            return fallbackMessage != null ? fallbackMessage : ErrorCode.UNKNOWN.getCode();
        }
        Locale locale = resolveLocale();
        try {
            return messageSource.getMessage(messageKey, args, locale);
        } catch (NoSuchMessageException ex) {
            return (fallbackMessage != null && !fallbackMessage.isBlank()) ? fallbackMessage : messageKey;
        }
    }

    @Override
    public String resolveForClient(ErrorCode errorCode, String rawMessage, Object... args) {
        ErrorCode safeCode = errorCode != null ? errorCode : ErrorCode.UNKNOWN;
        if (!safeCode.isExposeRawMessage()) {
            return resolve(safeCode, args);
        }
        if (rawMessage == null || rawMessage.isBlank()) {
            return resolve(safeCode, args);
        }
        // If callers pass an i18n key as the exception message, translate it transparently.
        Locale locale = resolveLocale();
        try {
            return messageSource.getMessage(rawMessage, args, locale);
        } catch (NoSuchMessageException ex) {
            return rawMessage;
        }
    }

    private Locale resolveLocale() {
        Locale locale = LocaleContextHolder.getLocale();
        return locale != null ? locale : I18nConfig.DEFAULT_LOCALE;
    }
}
