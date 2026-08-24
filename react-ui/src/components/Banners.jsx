import { AlertCircle, CheckCircle2 } from 'lucide-react';

export function ErrorBanner({ message }) {
    if (!message) return null;
    return (
        <div className="banner banner-error">
            <AlertCircle size={18} />
            <span>{message}</span>
        </div>
    );
}

export function SuccessBanner({ message }) {
    if (!message) return null;
    return (
        <div className="banner banner-success">
            <CheckCircle2 size={18} />
            <span>{message}</span>
        </div>
    );
}