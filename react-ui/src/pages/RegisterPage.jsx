import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Wallet, Mail, Lock, UserPlus } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { ErrorBanner } from '../components/Banners';

export default function RegisterPage() {
    const { register, isAuthenticated } = useAuth();
    const navigate = useNavigate();
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [confirmPassword, setConfirmPassword] = useState('');
    const [error, setError] = useState('');
    const [submitting, setSubmitting] = useState(false);

    useEffect(() => {
        if (isAuthenticated) navigate('/', { replace: true });
    }, [isAuthenticated, navigate]);

    async function handleSubmit(e) {
        e.preventDefault();
        setError('');

        if (password.length < 8) {
            setError('Parol kamida 8 ta belgidan iborat bo\'lishi kerak');
            return;
        }
        if (password !== confirmPassword) {
            setError('Parollar mos kelmadi');
            return;
        }

        setSubmitting(true);
        try {
            await register(email, password);
            navigate('/');
        } catch (err) {
            setError(err.message || "Ro'yxatdan o'tishda xatolik");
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
                <h1>Ro'yxatdan o'tish</h1>
                <p className="auth-subtitle">Yangi hamyon ochish uchun ma'lumotlaringizni kiriting</p>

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
                        placeholder="Kamida 8 ta belgi"
                        required
                    />
                </label>

                <label className="field">
          <span className="field-label">
            <Lock size={16} /> Parolni tasdiqlang
          </span>
                    <input
                        type="password"
                        value={confirmPassword}
                        onChange={(e) => setConfirmPassword(e.target.value)}
                        placeholder="••••••••"
                        required
                    />
                </label>

                <button type="submit" className="btn-primary btn-block" disabled={submitting}>
                    <UserPlus size={18} />
                    {submitting ? "Yaratilmoqda..." : "Ro'yxatdan o'tish"}
                </button>

                <p className="auth-switch">
                    Akkountingiz bormi? <Link to="/login">Kirish</Link>
                </p>
            </form>
        </div>
    );
}