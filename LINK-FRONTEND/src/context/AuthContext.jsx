import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  getStoredToken,
  isSessionIdleExpired,
  registerUnauthorizedHandler,
  setStoredToken,
  touchActivity,
} from '../services/api';
import { authService } from '../services/authService';
import { useToast } from '../hooks/useToast';
import { AuthContext } from './authContextObject';

const configuredIdleMinutes = Number(import.meta.env.VITE_IDLE_TIMEOUT_MINUTES || 15);
const IDLE_TIMEOUT_MS = (Number.isFinite(configuredIdleMinutes) && configuredIdleMinutes > 0
  ? configuredIdleMinutes
  : 15) * 60 * 1000;

export function AuthProvider({ children }) {
  const toast = useToast();
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(() => {
    const hasToken = Boolean(getStoredToken());
    if (hasToken && isSessionIdleExpired(IDLE_TIMEOUT_MS)) {
      setStoredToken(null);
      return false;
    }
    return hasToken;
  });
  const lastTouchRef = useRef(0);

  const clearSession = useCallback(() => {
    setStoredToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    registerUnauthorizedHandler((serverMessage) => {
      clearSession();
      if (serverMessage) {
        toast.info(serverMessage);
      }
    });
  }, [clearSession, toast]);

  useEffect(() => {
    let cancelled = false;
    const token = getStoredToken();
    if (!token) {
      return;
    }

    authService
      .me()
      .then((profile) => {
        if (!cancelled) {
          touchActivity();
          setUser(profile);
        }
      })
      .catch(() => {
        if (!cancelled) {
          clearSession();
        }
      })
      .finally(() => {
        if (!cancelled) {
          setLoading(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [clearSession]);

  const login = useCallback(async (credentials) => {
    const data = await authService.login(credentials);
    setStoredToken(data.accessToken);
    touchActivity();
    setUser(data.user);
    return data.user;
  }, []);

  const register = useCallback(async (payload) => {
    const data = await authService.register(payload);
    setStoredToken(data.accessToken);
    touchActivity();
    setUser(data.user);
    return data.user;
  }, []);

  const logout = useCallback(async () => {
    try {
      if (getStoredToken()) {
        await authService.logout();
      }
    } catch {
      // Clear local session even if server token already expired.
    } finally {
      clearSession();
    }
  }, [clearSession]);

  useEffect(() => {
    if (!user) return undefined;

    const recordActivity = () => {
      const now = Date.now();
      if (now - lastTouchRef.current >= 5000) {
        lastTouchRef.current = now;
        touchActivity();
      }
    };

    const enforceIdleLimit = () => {
      if (isSessionIdleExpired(IDLE_TIMEOUT_MS)) {
        logout();
        toast.info('Signed out due to inactivity.');
      }
    };

    const events = ['mousemove', 'mousedown', 'keydown', 'scroll', 'touchstart', 'click'];
    events.forEach((evt) => window.addEventListener(evt, recordActivity, { passive: true }));
    document.addEventListener('visibilitychange', enforceIdleLimit);
    const intervalId = window.setInterval(enforceIdleLimit, 15000);

    return () => {
      events.forEach((evt) => window.removeEventListener(evt, recordActivity));
      document.removeEventListener('visibilitychange', enforceIdleLimit);
      window.clearInterval(intervalId);
    };
  }, [user, logout, toast]);

  const refreshProfile = useCallback(async () => {
    const profile = await authService.me();
    setUser(profile);
    return profile;
  }, []);

  const updateSessionToken = useCallback((accessToken, nextUser) => {
    if (accessToken) {
      setStoredToken(accessToken);
      touchActivity();
    }
    if (nextUser) {
      setUser(nextUser);
    }
  }, []);

  const value = useMemo(() => ({
    user,
    isAuthenticated: Boolean(user),
    loading,
    login,
    register,
    logout,
    refreshProfile,
    updateSessionToken,
  }), [user, loading, login, register, logout, refreshProfile, updateSessionToken]);

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  );
}
