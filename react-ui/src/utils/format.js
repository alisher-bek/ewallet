// minor units (tiyin) -> "12 500 so'm" ko'rinishidagi o'qilishi qulay format
export function formatSoum(minorUnits) {
    const soum = (minorUnits ?? 0) / 100;
    return `${new Intl.NumberFormat('uz-UZ').format(soum)} so'm`;
}

export function formatDateTime(isoString) {
    if (!isoString) return '—';
    return new Date(isoString).toLocaleString('uz-UZ', {
        day: '2-digit',
        month: '2-digit',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
    });
}

export function initialsFromEmail(email) {
    if (!email) return '?';
    return email.slice(0, 2).toUpperCase();
}