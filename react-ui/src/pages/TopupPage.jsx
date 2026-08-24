import { useState } from 'react';
import { PlusCircle, Banknote } from 'lucide-react';
import { topup } from '../api/wallet';
import { ErrorBanner, SuccessBanner } from '../components/Banners';
import { formatSoum } from '../utils/format';

const QUICK_AMOUNTS = [10000, 50000, 100000, 500000];

export default function TopupPage() {
    const [amount, setAmount] = useState('');
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');
    const [submitting, setSubmitting] = useState(false);

    async function handleSubmit(e) {
        e.preventDefault();
        setError('');
        setSuccess('');

        const numericAmount = Number(amount);
        if (!numericAmount || numericAmount <= 0) {
            setError("Summani to'g'ri kiriting");
            return;
        }

        setSubmitting(true);
        try {
            const wallet = await topup(numericAmount);
            setSuccess(`Hamyon to'ldirildi. Yangi balans: ${formatSoum(wallet.balance)}`);
            setAmount('');
        } catch (err) {
            setError(err.message || "To'ldirishda xatolik");
        } finally {
            setSubmitting(false);
        }
    }

    return (
        <div className="page">
            <div className="page-header">
                <h1>Hamyonni to'ldirish</h1>
            </div>

            <div className="form-card">
                <div className="form-card-icon">
                    <Banknote size={22} />
                </div>

                <form className="simple-form" onSubmit={handleSubmit}>
                    <ErrorBanner message={error} />
                    <SuccessBanner message={success} />

                    <label className="field">
                        <span className="field-label">Summa (so'm)</span>
                        <input
                            type="number"
                            min="1"
                            step="1"
                            value={amount}
                            onChange={(e) => setAmount(e.target.value)}
                            placeholder="Masalan: 50000"
                            required
                        />
                    </label>

                    <div className="quick-amounts">
                        {QUICK_AMOUNTS.map((qa) => (
                            <button
                                type="button"
                                key={qa}
                                className="chip"
                                onClick={() => setAmount(String(qa))}
                            >
                                {new Intl.NumberFormat('uz-UZ').format(qa)}
                            </button>
                        ))}
                    </div>

                    <button type="submit" className="btn-primary btn-block" disabled={submitting}>
                        <PlusCircle size={18} />
                        {submitting ? "To'ldirilmoqda..." : "To'ldirish"}
                    </button>
                </form>
            </div>
        </div>
    );
}