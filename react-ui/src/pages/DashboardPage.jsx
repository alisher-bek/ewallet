import { useEffect, useState } from 'react';
import {
    Wallet,
    ArrowUpRight,
    ArrowDownLeft,
    PlusCircle,
    RefreshCcw,
} from 'lucide-react';
import { getMyWallet, getMyTransactions } from '../api/wallet';
import { formatSoum, formatDateTime } from '../utils/format';
import { ErrorBanner } from '../components/Banners';

const TX_META = {
    TOPUP: { label: "To'ldirish", icon: PlusCircle, sign: '+', tone: 'positive' },
    TRANSFER_IN: { label: 'Qabul qilingan', icon: ArrowDownLeft, sign: '+', tone: 'positive' },
    TRANSFER_OUT: { label: 'Yuborilgan', icon: ArrowUpRight, sign: '-', tone: 'negative' },
};

export default function DashboardPage() {
    const [wallet, setWallet] = useState(null);
    const [transactions, setTransactions] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    useEffect(() => {
        loadData();
    }, []);

    async function loadData() {
        setLoading(true);
        setError('');
        try {
            const [walletData, txPage] = await Promise.all([getMyWallet(), getMyTransactions(0, 10)]);
            setWallet(walletData);
            setTransactions(txPage.content || []);
        } catch (err) {
            setError(err.message);
        } finally {
            setLoading(false);
        }
    }

    if (loading) return <div className="full-page-loader">Yuklanmoqda...</div>;

    return (
        <div className="page">
            <div className="page-header">
                <h1>Dashboard</h1>
                <button className="icon-button" onClick={loadData} title="Yangilash">
                    <RefreshCcw size={18} />
                </button>
            </div>

            <ErrorBanner message={error} />

            <div className="balance-card">
                <div className="balance-card-icon">
                    <Wallet size={26} />
                </div>
                <div>
                    <div className="balance-label">Joriy balans</div>
                    <div className="balance-amount">{wallet ? formatSoum(wallet.balance) : '—'}</div>
                </div>
            </div>

            <section className="section">
                <h2>Oxirgi tranzaksiyalar</h2>

                {transactions.length === 0 ? (
                    <div className="empty-state">Hozircha tranzaksiyalar yo'q</div>
                ) : (
                    <div className="tx-list">
                        {transactions.map((tx) => {
                            const meta = TX_META[tx.type] ?? { label: tx.type, icon: Wallet, sign: '', tone: '' };
                            const Icon = meta.icon;
                            return (
                                <div key={tx.id} className="tx-row">
                                    <div className={`tx-icon tx-icon-${meta.tone}`}>
                                        <Icon size={18} />
                                    </div>
                                    <div className="tx-main">
                                        <div className="tx-title">{meta.label}</div>
                                        <div className="tx-date">{formatDateTime(tx.createdAt)}</div>
                                    </div>
                                    <div className={`tx-amount tx-amount-${meta.tone}`}>
                                        {meta.sign}
                                        {formatSoum(tx.amount)}
                                    </div>
                                </div>
                            );
                        })}
                    </div>
                )}
            </section>
        </div>
    );
}