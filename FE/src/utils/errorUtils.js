/**
 * Error Utility Facade
 * Re-exports SOLID error parsing and structured logging modules while preserving backward compatibility.
 */
import { logStructuredError, buildStructuredErrorLog, redactSensitiveData } from './error/errorLogger';
import { formatLocalizedErrorMessage, parseApiError } from './error/errorParser';

export { logStructuredError, buildStructuredErrorLog, redactSensitiveData, parseApiError };

export const logDevError = (context, error) => logStructuredError(context, error);

export const formatUserErrorMessage = (rawMsg, fallbackMessage = '') => formatLocalizedErrorMessage(rawMsg, fallbackMessage);

export const getFieldErrors = (error) => parseApiError(error).fieldErrors;

/**
 * Extract human-readable, localized error message from any backend error response or Error object.
 * Logs once if not already logged by the Axios response interceptor.
 */
export const getBackendErrorMessage = (error, fallbackMessage = '', context = '') => {
    const parsed = parseApiError(error, fallbackMessage);
    if (error && typeof error === 'object' && !error._loggedByInterceptor) {
        logStructuredError(context || 'Error Handler', error);
    }
    return parsed.message;
};
