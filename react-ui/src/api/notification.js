import { apiFetch } from './client';

export function getMyNotifications(page = 0, size = 20, read) {
    const readParam = read === undefined ? '' : `&read=${read}`;
    return apiFetch(`/api/v1/notifications/my?page=${page}&size=${size}${readParam}`);
}