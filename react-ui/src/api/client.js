const BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

export function getTokens() {
    return {
        accessToken: localStorage.getItem('accessToken'),
        refreshToken: localStorage.getItem('refreshToken'),
    };
}

export function setTokens({ accessToken, refreshToken }) {
    if (accessToken) localStorage.setItem('accessToken', accessToken);
    if (refreshToken) localStorage.setItem('refreshToken', refreshToken);
}

export function clearTokens() {
    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
}

// Bir vaqtning o'zida bir nechta so'rov 401 olsa ham, faqat BITTA refresh
// so'rovi yuborilishi uchun promise keshlanadi.
let refreshPromise = null;

async function refreshAccessToken() {
    const { refreshToken } = getTokens();
    if (!refreshToken) throw new Error('Refresh token topilmadi');

    if (!refreshPromise) {
        refreshPromise = fetch(`${BASE_URL}/api/v1/auth/refresh`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ refreshToken }),
        })
            .then(async (res) => {
                if (!res.ok) throw new Error('Refresh token yaroqsiz');
                const data = await res.json();
                setTokens(data);
                return data;
            })
            .finally(() => {
                refreshPromise = null;
            });
    }
    return refreshPromise;
}

/**
 * Barcha API so'rovlari shu funksiya orqali yuboriladi.
 * Access token muddati tugab, 401 kelsa — bir marta avtomatik refresh qilinadi va so'rov
 * qayta yuboriladi. Refresh ham muvaffaqiyatsiz bo'lsa — tokenlar tozalanib, /login'ga
 * yo'naltiriladi (talab: "Token muddati tugasa — avtomatik refresh yoki login'ga redirect").
 */
export async function apiFetch(
    path,
    { method = 'GET', body, headers = {}, idempotencyKey, skipAuth = false } = {},
) {
    const doFetch = async () => {
        const { accessToken } = getTokens();
        const finalHeaders = { 'Content-Type': 'application/json', ...headers };
        if (!skipAuth && accessToken) {
            finalHeaders.Authorization = `Bearer ${accessToken}`;
        }
        if (idempotencyKey) {
            finalHeaders['Idempotency-Key'] = idempotencyKey;
        }
        return fetch(`${BASE_URL}${path}`, {
            method,
            headers: finalHeaders,
            body: body ? JSON.stringify(body) : undefined,
        });
    };

    let response = await doFetch();

    if (response.status === 401 && !skipAuth) {
        try {
            await refreshAccessToken();
            response = await doFetch();
        } catch {
            clearTokens();
            window.location.href = '/login';
            throw new Error('Sessiya muddati tugadi, iltimos qayta kiring');
        }
    }

    if (!response.ok) {
        let message = `So'rov muvaffaqiyatsiz tugadi (${response.status})`;
        try {
            const errorBody = await response.json();
            if (errorBody?.message) message = errorBody.message;
        } catch {
            // javob JSON emas — standart xabar qoladi
        }
        const error = new Error(message);
        error.status = response.status;
        throw error;
    }

    if (response.status === 204) return null;
    return response.json();
}