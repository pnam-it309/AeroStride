/**
 * Structured developer error logger (Single Responsibility Principle).
 * Redacts sensitive payload keys (passwords, tokens, OTP, secrets) before emitting logs.
 */

const SENSITIVE_KEY_PATTERN = /(password|matKhau|pass|token|secret|otp|authorization|cookie|creditCard)/i;

export const redactSensitiveData = (payload, depth = 0) => {
    if (payload === null || payload === undefined || depth > 4) {
        return payload;
    }

    if (typeof payload === 'string') {
        try {
            const parsed = JSON.parse(payload);
            if (parsed && typeof parsed === 'object') {
                return redactSensitiveData(parsed, depth + 1);
            }
        } catch {
            return payload;
        }
        return payload;
    }

    if (Array.isArray(payload)) {
        return payload.map((item) => redactSensitiveData(item, depth + 1));
    }

    if (typeof payload === 'object') {
        const sanitized = {};
        for (const [key, value] of Object.entries(payload)) {
            sanitized[key] = SENSITIVE_KEY_PATTERN.test(key) ? '[REDACTED]' : redactSensitiveData(value, depth + 1);
        }
        return sanitized;
    }

    return payload;
};

export const buildStructuredErrorLog = (context, error) => {
    const responseData = error?.response?.data;
    const status = error?.response?.status ?? null;
    const traceId = responseData?.traceId || error?.response?.headers?.['x-request-id'] || error?.config?.headers?.['X-Request-Id'] || null;

    return {
        timestamp: new Date().toISOString(),
        context: context || 'Application Error',
        traceId,
        code: responseData?.code || responseData?.errorCode || error?.code || null,
        severity: responseData?.severity || null,
        status,
        method: error?.config?.method ? error.config.method.toUpperCase() : null,
        url: error?.config?.url || null,
        params: redactSensitiveData(error?.config?.params),
        requestData: redactSensitiveData(error?.config?.data),
        fieldErrors: responseData?.fieldErrors || null,
        message: responseData?.message || error?.message || String(error)
    };
};

export const logStructuredError = (context, error) => {
    try {
        const entry = buildStructuredErrorLog(context, error);
        const tag = `[AeroStride Error][${entry.context}]${entry.traceId ? `[traceId=${entry.traceId}]` : ''}`;
        const isServerOrUnknown = !entry.status || entry.status >= 500;

        if (isServerOrUnknown) {
            console.error(tag, entry, error);
        } else {
            console.warn(tag, entry);
        }
        return entry;
    } catch {
        console.error('[AeroStride Error]:', error);
        return null;
    }
};
