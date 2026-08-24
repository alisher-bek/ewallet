import { useState } from 'react';
import { Send, Mail } from 'lucide-react';
import { transfer } from '../api/wallet';
import { ErrorBanner, SuccessBanner } from '../components/Banners';
import { formatSoum } from '../utils/format';

export default function TransferPage() {
    const [toEmail, setToEmail] = useState('');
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
            const result = await transfer(toEmail, numericAmount);
            setSuccess(`Transfer muvaffaqiyatli! Qolgan balans: ${formatSoum(result.fromBalanceAfter)}`);
            setToEmail('');
            setAmount('');
        } catch (err) {
            // Backend'dan kelgan aniq xabar ("Mablag' yetarli emas" va h.k.) to'g'ridan-to'g'ri ko'rsatiladi
            setError(err.message || 'Transferda xatolik');
        } finally {
            setSubmitting(false);
        }
    }

    return (
        <div className="page">
            <div className="page-header">
                <h1>Pul o'tkazish</h1>
            </div>

            <div className="form-card">
                <div className="form-card-icon">
                    <Send size={22} />
                </div>

                <form className="simple-form" onSubmit={handleSubmit}>
                    <ErrorBanner message={error} />
                    <SuccessBanner message={success} />

                    <label className="field">
            <span className="field-label">
              <Mail size={16} /> Qabul qiluvchi email
            </span>
                        <input
                            type="email"
                            value={toEmail}
                            onChange={(e) => setToEmail(e.target.value)}
                            placeholder="masalan@example.com"
                            required
                        />
                    </label>

                    <label className="field">
                        <span className="field-label">Summa (so'm)</span>
                        <input
                            type="number"
                            min="1"
                            step="1"
                            value={amount}
                            onChange={(e) => setAmount(e.target.value)}
                            placeholder="Masalan: 10000"
                            required
                        />
                    </label>

                    <button type="submit" className="btn-primary btn-block" disabled={submitting}>
                        <Send size={18} />
                        {submitting ? 'Yuborilmoqda...' : "O'tkazish"}
                    </button>
                </form>
            </div>
        </div>
    );
}