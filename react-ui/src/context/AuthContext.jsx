import { createContext, useContext, useEffect, useState, useCallback } from 'react';
import { login as apiLogin, register as apiRegister, fetchMe } from '../api/auth';
import { getTokens, setTokens, clearTokens } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
    const [user, setUser] = useState(null);
    const [loading, setLoading] = useState(true);

    const loadUser = useCallback(async () => {
        const { accessToken } = getTokens();
        if (!accessToken) {
            setUser(null);
            setLoading(false);
            return;
        }
        try {
            const me = await fetchMe();
            setUser(me);
        } catch {
            setUser(null);
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        loadUser();
    }, [loadUser]);

    async function login(email, password) {
        const tokens = await apiLogin(email, password);
        setTokens(tokens);
        await loadUser();
    }

    async function register(email, password) {
        const tokens = await apiRegister(email, password);
        setTokens(tokens);
        await loadUser();
    }

    function logout() {
        clearTokens();
        setUser(null);
    }

    const value = { user, loading, login, register, logout, isAuthenticated: !!user };

    return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
    const ctx = useContext(AuthContext);
    if (!ctx) throw new Error('useAuth AuthProvider ichida ishlatilishi kerak');
    return ctx;
}