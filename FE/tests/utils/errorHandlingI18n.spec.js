import { describe, it, expect, beforeEach, vi } from 'vitest';
import { t, setLocale, getLocale } from '@/i18n';
import viLocale from '@/i18n/locales/vi';
import enLocale from '@/i18n/locales/en';
import {
    parseApiError,
    getBackendErrorMessage,
    formatUserErrorMessage,
    redactSensitiveData,
    buildStructuredErrorLog
} from '@/utils/errorUtils';

describe('FE i18n & SOLID Error Handling', () => {
    beforeEach(() => {
        setLocale('vi');
    });

    it('switches locales cleanly and interpolates placeholders', () => {
        expect(getLocale()).toBe('vi');
        expect(t('common.processing')).toBe('Đang xử lý');
        expect(t('error.http.generic', { status: 418 })).toContain('418');

        setLocale('en');
        expect(getLocale()).toBe('en');
        expect(t('common.processing')).toBe('Processing');
        expect(t('error.ERR_UNAUTHORIZED')).toBe('Your session has expired. Please sign in again.');
    });

    it('enforces 1:1 key parity, pure language separation, and zero decorative symbols in VI and EN locales', () => {
        const flatten = (obj, prefix = '') =>
            Object.entries(obj).reduce((acc, [k, v]) => {
                const path = prefix ? `${prefix}.${k}` : k;
                if (v && typeof v === 'object') Object.assign(acc, flatten(v, path));
                else acc[path] = String(v);
                return acc;
            }, {});

        const viFlat = flatten(viLocale);
        const enFlat = flatten(enLocale);
        expect(Object.keys(viFlat).sort()).toEqual(Object.keys(enFlat).sort());

        const uiKeys = Object.keys(viFlat).filter((k) => !k.startsWith('error.'));
        const forbiddenSymbols = /[/&•—→…]|\.\.\.|[()[\]]/;
        const mixedEnglishInVi = /\b(CMS|Banner|POS|Voucher|size|Filter|Reset|Tab|Dashboard)\b/i;

        for (const key of uiKeys) {
            expect(viFlat[key], `VI symbol check failed on ${key}`).not.toMatch(forbiddenSymbols);
            expect(enFlat[key], `EN symbol check failed on ${key}`).not.toMatch(forbiddenSymbols);
            expect(viFlat[key], `Mixed English in VI on ${key}`).not.toMatch(mixedEnglishInVi);
        }
    });

    it('parses structured backend error with traceId, code, and fieldErrors', () => {
        const axiosError = {
            config: { method: 'post', url: '/api/v1/admin/products' },
            response: {
                status: 400,
                data: {
                    code: 'ERR_VAL_INVALID_PARAMS',
                    severity: 'SYNTAX',
                    traceId: 'trace-fe-123',
                    message: 'Tên sản phẩm không được trống',
                    fieldErrors: { tenSanPham: 'Không được trống' }
                }
            }
        };

        const parsed = parseApiError(axiosError);
        expect(parsed.status).toBe(400);
        expect(parsed.code).toBe('ERR_VAL_INVALID_PARAMS');
        expect(parsed.traceId).toBe('trace-fe-123');
        expect(parsed.message).toBe('Tên sản phẩm không được trống');
        expect(parsed.fieldErrors).toEqual({ tenSanPham: 'Không được trống' });
    });

    it('translates backend error codes and HTTP status errors in active locale', () => {
        setLocale('en');
        expect(formatUserErrorMessage('ERR_RATE_LIMIT')).toBe('Too many requests. Please wait a moment and try again.');
        expect(formatUserErrorMessage('Request failed with status code 403')).toBe(
            'You do not have permission to perform this action.'
        );
        expect(formatUserErrorMessage('Network Error')).toBe(
            'Unable to connect to the server. Please check your network connection.'
        );
    });

    it('redacts sensitive fields in structured developer error logs', () => {
        const redacted = redactSensitiveData(
            JSON.stringify({
                username: 'admin',
                password: 'super-secret-password',
                matKhau: '123456',
                nested: { refreshToken: 'tok-xyz', otpCode: '999999', note: 'ok' }
            })
        );

        expect(redacted.username).toBe('admin');
        expect(redacted.password).toBe('[REDACTED]');
        expect(redacted.matKhau).toBe('[REDACTED]');
        expect(redacted.nested.refreshToken).toBe('[REDACTED]');
        expect(redacted.nested.otpCode).toBe('[REDACTED]');
        expect(redacted.nested.note).toBe('ok');

        const logEntry = buildStructuredErrorLog('Auth', {
            config: {
                method: 'post',
                url: '/api/v1/auth/login',
                headers: { 'X-Request-Id': 'req-abc' },
                data: JSON.stringify({ username: 'admin', password: 'secret' })
            },
            response: { status: 401, data: { code: 'ERR_WRONG_PASSWORD', message: 'Wrong password' } }
        });

        expect(logEntry.traceId).toBe('req-abc');
        expect(logEntry.code).toBe('ERR_WRONG_PASSWORD');
        expect(logEntry.requestData.password).toBe('[REDACTED]');
    });

    it('does not double-log when error was already logged by Axios interceptor', () => {
        const warnSpy = vi.spyOn(console, 'warn').mockImplementation(() => {});
        const err = {
            _loggedByInterceptor: true,
            response: { status: 404, data: { code: 'ERR_NOT_FOUND' } }
        };

        const msg = getBackendErrorMessage(err);
        expect(msg).toBe('Không tìm thấy dữ liệu yêu cầu.');
        expect(warnSpy).not.toHaveBeenCalled();
        warnSpy.mockRestore();
    });
});
