import { apiFetch } from './client';

export function getMyWallet() {
    return apiFetch('/api/v1/wallets/my');
}

// Foydalanuvchi so'mda kiritadi, backend'ga minor units'da (tiyin, long) yuboriladi.
export function topup(amountInSoum) {
    const amountInTiyin = Math.round(amountInSoum * 100);
    return apiFetch('/api/v1/wallets/my/topup', {
        method: 'POST',
        body: { amount: amountInTiyin },
        idempotencyKey: crypto.randomUUID(),
    });
}

export function transfer(toEmail, amountInSoum) {
    const amountInTiyin = Math.round(amountInSoum * 100);
    return apiFetch('/api/v1/transfers', {
        method: 'POST',
        body: { toEmail, amount: amountInTiyin },
        idempotencyKey: crypto.randomUUID(),
    });
}

export function getMyTransactions(page = 0, size = 10) {
    return apiFetch(`/api/v1/wallets/my/transactions?page=${page}&size=${size}&sort=createdAt,desc`);
}