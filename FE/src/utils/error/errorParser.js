import { t } from '@/i18n';
import { BACKEND_ERROR_CODE_KEYS, HTTP_STATUS_I18N_KEYS, TECHNICAL_PATTERN_I18N_RULES } from './errorCodes';

/**
 * Pure error parsing and localization helpers (SRP / DIP on i18n.t).
 * Does NOT perform logging side-effects so callers can compose parsing and logging cleanly.
 */

const resolveStatusMessage = (status, fallbackKey = 'common.operationFailed') => {
    const numeric = Number(status);
    if (!Number.isFinite(numeric)) {
        return t(fallbackKey);
    }
    if (HTTP_STATUS_I18N_KEYS[numeric]) {
        return t(HTTP_STATUS_I18N_KEYS[numeric]);
    }
    if (numeric >= 500) {
        return t('error.http.500');
    }
    return t('error.http.generic', { status: numeric });
};

export const formatLocalizedErrorMessage = (rawMsg, fallbackMessage = '') => {
    const resolvedFallback = fallbackMessage || t('common.operationFailed');
    if (!rawMsg) return resolvedFallback;
    if (typeof rawMsg !== 'string') return String(rawMsg);

    const trimmed = rawMsg.trim();
    if (!trimmed) return resolvedFallback;

    if (BACKEND_ERROR_CODE_KEYS[trimmed]) {
        return t(BACKEND_ERROR_CODE_KEYS[trimmed]);
    }

    for (const rule of TECHNICAL_PATTERN_I18N_RULES) {
        if (rule.pattern.test(trimmed)) {
            return t(rule.key);
        }
    }

    const statusMatch = trimmed.match(/Request failed with status code (\d+)/i);
    if (statusMatch) {
        return resolveStatusMessage(statusMatch[1]);
    }

    if (/^\d{3}$/.test(trimmed)) {
        const numeric = Number(trimmed);
        if (numeric === 401) return t('error.ERR_UNAUTHORIZED');
        if (numeric === 404) return t('error.ERR_NOT_FOUND');
        return resolveStatusMessage(numeric);
    }

    return trimmed;
};

export const parseApiError = (error, fallbackMessage = '') => {
    const resolvedFallback = fallbackMessage || t('common.operationFailed');
    if (!error) {
        return { status: null, code: null, message: resolvedFallback, fieldErrors: null, traceId: null, severity: null };
    }

    if (typeof error === 'string') {
        return {
            status: null,
            code: null,
            message: formatLocalizedErrorMessage(error, resolvedFallback),
            fieldErrors: null,
            traceId: null,
            severity: null
        };
    }

    const response = error.response;
    const data = response?.data;
    const status = response?.status ?? null;
    const code = data?.code || data?.errorCode || error?.code || null;
    const traceId = data?.traceId || response?.headers?.['x-request-id'] || error?.config?.headers?.['X-Request-Id'] || null;
    const severity = data?.severity || null;
    const fieldErrors = data?.fieldErrors && typeof data.fieldErrors === 'object' ? data.fieldErrors : null;

    // 1. Prefer specific backend domain message when present (unless it's a raw technical string)
    let rawMessage = null;
    if (typeof data === 'string' && data.trim()) {
        rawMessage = data.trim();
    } else if (data && typeof data === 'object') {
        rawMessage = data.message || data.detail || null;
    }

    let resolvedMessage;
    if (rawMessage && !BACKEND_ERROR_CODE_KEYS[rawMessage]) {
        resolvedMessage = formatLocalizedErrorMessage(rawMessage, resolvedFallback);
    } else if (code && BACKEND_ERROR_CODE_KEYS[code]) {
        resolvedMessage = t(BACKEND_ERROR_CODE_KEYS[code]);
    } else if (status) {
        resolvedMessage = resolveStatusMessage(status);
    } else if (error.message) {
        resolvedMessage = formatLocalizedErrorMessage(error.message, resolvedFallback);
    } else {
        resolvedMessage = resolvedFallback;
    }

    return {
        status,
        code,
        message: resolvedMessage,
        fieldErrors,
        traceId,
        severity
    };
};
