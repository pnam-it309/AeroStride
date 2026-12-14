export default {
    common: {
        processing: 'Processing...',
        operationFailed: 'Operation failed',
        appUpdateReload: 'A new application version was detected, reloading automatically...'
    },
    error: {
        // Backend ErrorCode mappings
        ERR_UNAUTHORIZED: 'Your session has expired. Please sign in again.',
        ERR_FORBIDDEN: 'You do not have permission to perform this action.',
        ERR_NOT_FOUND: 'Requested data was not found.',
        ERR_RESOURCE_NOT_FOUND: 'The requested resource does not exist.',
        ERR_DUPLICATE_RESOURCE: 'This record already exists in the system.',
        ERR_RATE_LIMIT: 'Too many requests. Please wait a moment and try again.',
        ERR_INVALID_ARGUMENT: 'Invalid input provided.',
        ERR_VAL_BAD_REQUEST: 'Input validation failed. Please check your entries.',
        ERR_VAL_INVALID_PARAMS: 'Input validation failed. Please check your entries.',
        ERR_WRONG_PASSWORD: 'Incorrect password. Please check and try again.',
        ERR_USER_NOT_FOUND: 'Account does not exist in the system.',
        ERR_JSON_PARSE: 'Malformed request payload.',
        ERR_MISSING_PARAMETER: 'A required request parameter is missing.',
        ERR_TYPE_MISMATCH: 'Invalid parameter type.',
        ERR_METHOD_NOT_ALLOWED: 'HTTP method is not supported for this endpoint.',
        ERR_BUSINESS_LOGIC: 'Request cannot be processed due to a business rule violation.',
        ERR_EMAIL_PROCESSING: 'Unable to send email right now. Please try again later.',
        ERR_EXCEL_PROCESSING: 'Unable to process the Excel file. Please verify the file format.',
        ERR_STORAGE_PROCESSING: 'Unable to store or retrieve file right now.',
        ERR_SYSTEM_INTERNAL: 'A server error occurred. Please try again later.',
        ERR_INTERNAL_SERVER: 'Internal server error. Please try again later.',
        ERR_UNKNOWN: 'An unknown error occurred. Please try again later.',

        // HTTP status fallbacks
        http: {
            400: 'Invalid request data. Please check your input.',
            401: 'Your session has expired or is invalid. Please sign in again.',
            403: 'You do not have permission to perform this action.',
            404: 'Requested data was not found or has been deleted.',
            409: 'Data already exists or a conflict occurred.',
            422: 'Unprocessable data format. Please check your input.',
            429: 'Too many requests. Please try again in a few minutes.',
            500: 'The server encountered an issue. Please try again later.',
            generic: 'Request failed (Error code {status}). Please try again.'
        },

        // Network & Transport
        network: {
            offline: 'Unable to connect to the server. Please check your network connection.',
            timeout: 'The request timed out. Please try again later.',
            aborted: 'The request connection was aborted. Please try again.'
        },

        // Auth technical patterns
        auth: {
            unauthorized: 'Please sign in to continue.',
            badCredentials: 'Incorrect username or password.',
            accountLocked: 'This account has been locked or disabled.',
            invalidToken: 'Invalid session token. Please sign in again.'
        }
    }
};
