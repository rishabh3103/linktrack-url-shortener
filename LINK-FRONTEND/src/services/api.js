import axios from 'axios';

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/+$/, '');
const TOKEN_STORAGE_KEY = 'linktrack_access_token';
const LAST_ACTIVITY_KEY = 'linktrack_last_activity';

// Clear any legacy localStorage token so closed tabs/restarts never auto-restore old sessions.
try {
  localStorage.removeItem(TOKEN_STORAGE_KEY);
} catch {
  // Ignore storage restrictions.
}

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

export function getStoredToken() {
  return sessionStorage.getItem(TOKEN_STORAGE_KEY);
}

export function setStoredToken(token) {
  try {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
  } catch {
    // Ignore storage restrictions.
  }
  if (token) {
    sessionStorage.setItem(TOKEN_STORAGE_KEY, token);
  } else {
    sessionStorage.removeItem(TOKEN_STORAGE_KEY);
    sessionStorage.removeItem(LAST_ACTIVITY_KEY);
  }
}

export function touchActivity() {
  sessionStorage.setItem(LAST_ACTIVITY_KEY, String(Date.now()));
}

export function getLastActivity() {
  const raw = sessionStorage.getItem(LAST_ACTIVITY_KEY);
  const parsed = raw ? Number(raw) : NaN;
  return Number.isFinite(parsed) ? parsed : null;
}

export function isSessionIdleExpired(idleTimeoutMs) {
  const last = getLastActivity();
  if (!last) return false;
  return Date.now() - last >= idleTimeoutMs;
}

apiClient.interceptors.request.use((config) => {
  const token = getStoredToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

let unauthorizedHandler = null;

export function registerUnauthorizedHandler(handler) {
  unauthorizedHandler = handler;
}

apiClient.interceptors.response.use(
  (response) => {
    if (getStoredToken()) {
      touchActivity();
    }
    return response;
  },
  (error) => {
    const status = error?.response?.status;
    const url = error?.config?.url || '';
    const isAuthAttempt = url.includes('/api/auth/login') || url.includes('/api/auth/register');

    if (status === 401 && !isAuthAttempt && typeof unauthorizedHandler === 'function') {
      unauthorizedHandler(error?.response?.data?.message);
    }
    return Promise.reject(error);
  }
);

export { API_BASE_URL };
