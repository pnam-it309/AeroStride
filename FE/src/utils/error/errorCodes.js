/**
 * Single Source of Truth mapping backend error codes, HTTP statuses, and technical patterns to i18n keys.
 * Zero hardcoded user-facing strings live here (Open/Closed Principle).
 */

export const BACKEND_ERROR_CODE_KEYS = Object.freeze({
    ERR_UNAUTHORIZED: 'error.ERR_UNAUTHORIZED',
    ERR_FORBIDDEN: 'error.ERR_FORBIDDEN',
    ERR_NOT_FOUND: 'error.ERR_NOT_FOUND',
    ERR_RESOURCE_NOT_FOUND: 'error.ERR_RESOURCE_NOT_FOUND',
    ERR_DUPLICATE_RESOURCE: 'error.ERR_DUPLICATE_RESOURCE',
    ERR_RATE_LIMIT: 'error.ERR_RATE_LIMIT',
    ERR_INVALID_ARGUMENT: 'error.ERR_INVALID_ARGUMENT',
    ERR_VAL_BAD_REQUEST: 'error.ERR_VAL_BAD_REQUEST',
    ERR_VAL_INVALID_PARAMS: 'error.ERR_VAL_INVALID_PARAMS',
    ERR_WRONG_PASSWORD: 'error.ERR_WRONG_PASSWORD',
    ERR_USER_NOT_FOUND: 'error.ERR_USER_NOT_FOUND',
    ERR_JSON_PARSE: 'error.ERR_JSON_PARSE',
    ERR_MISSING_PARAMETER: 'error.ERR_MISSING_PARAMETER',
    ERR_TYPE_MISMATCH: 'error.ERR_TYPE_MISMATCH',
    ERR_METHOD_NOT_ALLOWED: 'error.ERR_METHOD_NOT_ALLOWED',
    ERR_BUSINESS_LOGIC: 'error.ERR_BUSINESS_LOGIC',
    ERR_EMAIL_PROCESSING: 'error.ERR_EMAIL_PROCESSING',
    ERR_EXCEL_PROCESSING: 'error.ERR_EXCEL_PROCESSING',
    ERR_STORAGE_PROCESSING: 'error.ERR_STORAGE_PROCESSING',
    ERR_SYSTEM_INTERNAL: 'error.ERR_SYSTEM_INTERNAL',
    ERR_INTERNAL_SERVER: 'error.ERR_INTERNAL_SERVER',
    ERR_UNKNOWN: 'error.ERR_UNKNOWN'
});

export const HTTP_STATUS_I18N_KEYS = Object.freeze({
    400: 'error.http.400',
    401: 'error.http.401',
    403: 'error.http.403',
    404: 'error.http.404',
    409: 'error.http.409',
    422: 'error.http.422',
    429: 'error.http.429',
    500: 'error.http.500'
});

export const TECHNICAL_PATTERN_I18N_RULES = Object.freeze([
    { pattern: /Request failed with status code 401/i, key: 'error.http.401' },
    { pattern: /Request failed with status code 403/i, key: 'error.http.403' },
    { pattern: /Request failed with status code 404/i, key: 'error.http.404' },
    { pattern: /Request failed with status code 400/i, key: 'error.http.400' },
    { pattern: /Request failed with status code 409/i, key: 'error.http.409' },
    { pattern: /Request failed with status code 422/i, key: 'error.http.422' },
    { pattern: /Request failed with status code 429/i, key: 'error.http.429' },
    { pattern: /Request failed with status code 50\d/i, key: 'error.http.500' },
    { pattern: /Network Error|Failed to fetch/i, key: 'error.network.offline' },
    { pattern: /timeout of \d+ms exceeded/i, key: 'error.network.timeout' },
    { pattern: /ECONNABORTED/i, key: 'error.network.aborted' },
    { pattern: /^Unauthorized$/i, key: 'error.auth.unauthorized' },
    { pattern: /Full authentication is required|JWT expired|Token expired/i, key: 'error.http.401' },
    { pattern: /Invalid token|Token is invalid/i, key: 'error.auth.invalidToken' },
    { pattern: /Bad credentials/i, key: 'error.auth.badCredentials' },
    { pattern: /^Forbidden$|Access is denied|Access Denied/i, key: 'error.http.403' },
    { pattern: /User not found/i, key: 'error.ERR_USER_NOT_FOUND' },
    { pattern: /User is disabled|Account is locked/i, key: 'error.auth.accountLocked' },
    { pattern: /Validation failed/i, key: 'error.ERR_VAL_INVALID_PARAMS' },
    { pattern: /Duplicate resource|Duplicate entry/i, key: 'error.ERR_DUPLICATE_RESOURCE' },
    { pattern: /An unexpected server error occurred|Internal Server Error/i, key: 'error.http.500' }
]);
