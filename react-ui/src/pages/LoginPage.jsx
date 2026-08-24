import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Wallet, Mail, Lock, LogIn } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { ErrorBanner } from '../components/Banners';

export default function LoginPage() {
    const { login, isAuthenticated } = useAuth();
    const navigate = useNavigate();
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [error, setError] = useState('');
    const [submitting, setSubmitting] = useState(false);

    useEffect(() => {
        if (isAuthenticated) navigate('/', { replace: true });
    }, [isAuthenticated, navigate]);

    async function handleSubmit(e) {
        e.preventDefault();
        setError('');
        setSubmitting(true);
        try {
            await login(email, password);
            navigate('/');
        } catch (err) {
            setError(err.message || 'Login xato');
        } finally {
            setSubmitting(false);
        }
    }

    return (
        <div className="auth-page">
            <form className="auth-card" onSubmit={handleSubmit}>
                <div className="auth-logo">
                    <Wallet size={28} />
                </div>
                <h1>Xush kelibsiz</h1>
                <p className="auth-subtitle">Hamyoningizga kirish uchun ma'lumotlaringizni kiriting</p>

                <ErrorBanner message={error} />

                <label className="field">
          <span className="field-label">
            <Mail size={16} /> Email
          </span>
                    <input
                        type="email"
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                        placeholder="siz@example.com"
                        required
                    />
                </label>

                <label className="field">
          <span className="field-label">
            <Lock size={16} /> Parol
          </span>
                    <input
                        type="password"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        placeholder="••••••••"
                        required
                    />
                </label>

                <button type="submit" className="btn-primary btn-block" disabled={submitting}>
                    <LogIn size={18} />
                    {submitting ? 'Kirilmoqda...' : 'Kirish'}
                </button>

                <p className="auth-switch">
                    Akkountingiz yo'qmi? <Link to="/register">Ro'yxatdan o'tish</Link>
                </p>
            </form>
        </div>
    );
}