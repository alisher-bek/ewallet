import { apiFetch } from './client';

export function register(email, password) {
    return apiFetch('/api/v1/auth/register', {
        method: 'POST',
        body: { email, password },
        skipAuth: true,
    });
}

export function login(email, password) {
    return apiFetch('/api/v1/auth/login', {
        method: 'POST',
        body: { email, password },
        skipAuth: true,
    });
}

export function fetchMe() {
    return apiFetch('/api/v1/users/me');
}