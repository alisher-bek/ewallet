import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
    LayoutDashboard,
    ArrowLeftRight,
    PlusCircle,
    Bell,
    User,
    LogOut,
    Wallet,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { initialsFromEmail } from '../utils/format';

const NAV_ITEMS = [
    { to: '/', label: 'Dashboard', icon: LayoutDashboard, end: true },
    { to: '/topup', label: "To'ldirish", icon: PlusCircle },
    { to: '/transfer', label: 'Transfer', icon: ArrowLeftRight },
    { to: '/notifications', label: 'Bildirishnomalar', icon: Bell },
    { to: '/profile', label: 'Profil', icon: User },
];

export default function Layout() {
    const { user, logout } = useAuth();
    const navigate = useNavigate();

    function handleLogout() {
        logout();
        navigate('/login');
    }

    return (
        <div className="app-shell">
            <aside className="sidebar">
                <div className="sidebar-brand">
          <span className="brand-icon">
            <Wallet size={20} />
          </span>
                    <span className="brand-text">E-Wallet</span>
                </div>

                <nav className="sidebar-nav">
                    {NAV_ITEMS.map(({ to, label, icon: Icon, end }) => (
                        <NavLink
                            key={to}
                            to={to}
                            end={end}
                            className={({ isActive }) => `sidebar-link${isActive ? ' active' : ''}`}
                        >
                            <Icon size={18} />
                            <span>{label}</span>
                        </NavLink>
                    ))}
                </nav>

                <div className="sidebar-user">
                    <div className="avatar">{initialsFromEmail(user?.email)}</div>
                    <div className="sidebar-user-info">
            <span className="sidebar-user-email" title={user?.email}>
              {user?.email}
            </span>
                    </div>
                    <button className="icon-button" onClick={handleLogout} title="Chiqish">
                        <LogOut size={18} />
                    </button>
                </div>
            </aside>

            <main className="content">
                <Outlet />
            </main>
        </div>
    );
}