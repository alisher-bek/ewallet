import { useEffect, useState } from 'react';
import { Bell, ArrowUpRight, ArrowDownLeft, PlusCircle, Circle } from 'lucide-react';
import { getMyNotifications } from '../api/notification';
import { formatDateTime } from '../utils/format';
import { ErrorBanner } from '../components/Banners';

const FILTERS = [
    { key: 'all', label: 'Barchasi', value: undefined },
    { key: 'unread', label: "O'qilmagan", value: false },
    { key: 'read', label: "O'qilgan", value: true },
];

function iconForTitle(title = '') {
    if (title.includes("to'ldi")) return PlusCircle;
    if (title.includes('yuborildi')) return ArrowUpRight;
    if (title.includes('qabul')) return ArrowDownLeft;
    return Bell;
}

export default function NotificationsPage() {
    const [notifications, setNotifications] = useState([]);
    const [filterKey, setFilterKey] = useState('all');
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    useEffect(() => {
        load();
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [filterKey]);

    async function load() {
        setLoading(true);
        setError('');
        try {
            const readValue = FILTERS.find((f) => f.key === filterKey)?.value;
            const data = await getMyNotifications(0, 50, readValue);
            setNotifications(data.content || []);
        } catch (err) {
            setError(err.message);
        } finally {
            setLoading(false);
        }
    }

    return (
        <div className="page">
            <div className="page-header">
                <h1>Bildirishnomalar</h1>
            </div>

            <div className="filter-tabs">
                {FILTERS.map((f) => (
                    <button
                        key={f.key}
                        className={`filter-tab${filterKey === f.key ? ' active' : ''}`}
                        onClick={() => setFilterKey(f.key)}
                    >
                        {f.label}
                    </button>
                ))}
            </div>

            <ErrorBanner message={error} />

            {loading ? (
                <div className="full-page-loader">Yuklanmoqda...</div>
            ) : notifications.length === 0 ? (
                <div className="empty-state">
                    <Bell size={28} />
                    <p>Bildirishnomalar yo'q</p>
                </div>
            ) : (
                <div className="notification-list">
                    {notifications.map((n) => {
                        const Icon = iconForTitle(n.title);
                        return (
                            <div key={n.id} className={`notification-card${n.read ? '' : ' unread'}`}>
                                <div className="notification-icon">
                                    <Icon size={18} />
                                </div>
                                <div className="notification-body">
                                    <div className="notification-title-row">
                                        <span className="notification-title">{n.title}</span>
                                        {!n.read && <Circle className="unread-dot" size={8} fill="currentColor" />}
                                    </div>
                                    <div className="notification-message">{n.message}</div>
                                    <div className="notification-time">{formatDateTime(n.createdAt)}</div>
                                </div>
                            </div>
                        );
                    })}
                </div>
            )}
        </div>
    );
}