import { useEffect, useState } from 'react';
import { Mail, Calendar, Hash, Wallet as WalletIcon, ShieldCheck } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { getMyWallet } from '../api/wallet';
import { formatDateTime, formatSoum, initialsFromEmail } from '../utils/format';
import { ErrorBanner } from '../components/Banners';

export default function ProfilePage() {
    const { user } = useAuth();
    const [wallet, setWallet] = useState(null);
    const [error, setError] = useState('');

    useEffect(() => {
        getMyWallet()
            .then(setWallet)
            .catch((err) => setError(err.message));
    }, []);

    return (
        <div className="page">
            <div className="page-header">
                <h1>Profil</h1>
            </div>

            <ErrorBanner message={error} />

            <div className="profile-card">
                <div className="profile-avatar">{initialsFromEmail(user?.email)}</div>
                <div className="profile-email">{user?.email}</div>
                <div className="profile-badge">
                    <ShieldCheck size={14} />
                    <span>Tasdiqlangan hisob</span>
                </div>
            </div>

            <div className="info-grid">
                <div className="info-card">
                    <div className="info-icon">
                        <Hash size={18} />
                    </div>
                    <div>
                        <div className="info-label">Foydalanuvchi ID</div>
                        <div className="info-value">{user?.id ?? '—'}</div>
                    </div>
                </div>

                <div className="info-card">
                    <div className="info-icon">
                        <Mail size={18} />
                    </div>
                    <div>
                        <div className="info-label">Email</div>
                        <div className="info-value">{user?.email ?? '—'}</div>
                    </div>
                </div>

                <div className="info-card">
                    <div className="info-icon">
                        <Calendar size={18} />
                    </div>
                    <div>
                        <div className="info-label">Ro'yxatdan o'tgan sana</div>
                        <div className="info-value">{formatDateTime(user?.createdAt)}</div>
                    </div>
                </div>

                <div className="info-card">
                    <div className="info-icon">
                        <WalletIcon size={18} />
                    </div>
                    <div>
                        <div className="info-label">Hamyon balansi</div>
                        <div className="info-value">{wallet ? formatSoum(wallet.balance) : '—'}</div>
                    </div>
                </div>
            </div>
        </div>
    );
}