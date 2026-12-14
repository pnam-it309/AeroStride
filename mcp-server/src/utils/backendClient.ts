export function getBackendApiBaseUrl(): string {
    if (process.env.BACKEND_URL) {
        return process.env.BACKEND_URL.replace(/\/+$/, '');
    }
    const backendHost = process.env.BACKEND_HOST || 'localhost';
    const backendPort = process.env.BE_INTERNAL_PORT || process.env.BACKEND_PORT || '8080';
    const apiPrefix = process.env.APP_API_PREFIX || '/api/v1';
    const protocol = backendHost.startsWith('http') ? '' : 'http://';
    const portStr = (backendHost.includes(':') || backendHost.startsWith('https://')) ? '' : `:${backendPort}`;
    return `${protocol}${backendHost}${portStr}${apiPrefix}`.replace(/\/+$/, '');
}

export async function fetchBackendJson<T = unknown>(pathWithQuery: string, timeoutMs = 10000): Promise<T> {
    const url = `${getBackendApiBaseUrl()}${pathWithQuery.startsWith('/') ? pathWithQuery : `/${pathWithQuery}`}`;
    const response = await fetch(url, {
        signal: AbortSignal.timeout(timeoutMs),
    });
    if (!response.ok) {
        throw new Error(`Backend API returned status ${response.status}`);
    }
    return (await response.json()) as T;
}

export function formatVnd(amount: number | undefined | null): string {
    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(amount || 0);
}
