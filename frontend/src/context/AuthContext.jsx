import { useCallback, useEffect, useMemo, useState } from 'react';
import i18n from '../i18n';
import { STORAGE_KEYS, UNAUTHORIZED_EVENT } from '../config/apiConfig';
import apiClient from '../services/apiClient';
import { authService } from '../services/authService';
import { isJwtExpired } from '../utils/formatters';
import { AuthContext } from './authContextObject';

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => {
    const stored = localStorage.getItem(STORAGE_KEYS.TOKEN);
    if (!stored || isJwtExpired(stored)) {
      localStorage.removeItem(STORAGE_KEYS.TOKEN);
      localStorage.removeItem(STORAGE_KEYS.USER);
      return null;
    }
    return stored;
  });

  const [user, setUser] = useState(() => {
    const storedToken = localStorage.getItem(STORAGE_KEYS.TOKEN);
    if (!storedToken || isJwtExpired(storedToken)) return null;
    try {
      const raw = localStorage.getItem(STORAGE_KEYS.USER);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });

  const [initializing, setInitializing] = useState(Boolean(token));
  const [sessionNotice, setSessionNotice] = useState('');
  const [photoState, setPhotoState] = useState({ key: '', src: '' });

  const photoKey = token && user?.profilePhotoUrl ? `${user.id || ''}:${user.profilePhotoUrl}` : '';

  const clearSession = useCallback((notice = '') => {
    localStorage.removeItem(STORAGE_KEYS.TOKEN);
    localStorage.removeItem(STORAGE_KEYS.USER);
    setToken(null);
    setUser(null);
    if (notice) setSessionNotice(notice);
  }, []);

  useEffect(() => {
    const handleUnauthorized = (event) => {
      clearSession(event?.detail?.message || i18n.t('common.errors.sessionExpired'));
    };
    window.addEventListener(UNAUTHORIZED_EVENT, handleUnauthorized);
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, handleUnauthorized);
  }, [clearSession]);

  useEffect(() => {
    if (!token) {
      return undefined;
    }

    let active = true;
    authService
      .getAuthProfile()
      .then((res) => {
        if (!active) return;
        if (res?.user) {
          setUser(res.user);
          localStorage.setItem(STORAGE_KEYS.USER, JSON.stringify(res.user));
        }
      })
      .catch((err) => {
        const status = err?.response?.status;
        if (active && (status === 401 || status === 403)) {
          clearSession(i18n.t('common.errors.sessionInvalid'));
        }
      })
      .finally(() => {
        if (active) setInitializing(false);
      });

    return () => {
      active = false;
    };
  }, [token, clearSession]);

  useEffect(() => {
    if (!photoKey || !user?.profilePhotoUrl) {
      return undefined;
    }

    let active = true;
    let objectUrl = '';

    apiClient
      .get(user.profilePhotoUrl, { responseType: 'blob' })
      .then((res) => {
        if (!active || !res?.data) return;
        objectUrl = URL.createObjectURL(res.data);
        setPhotoState({ key: photoKey, src: objectUrl });
      })
      .catch(() => {
        if (active) setPhotoState({ key: photoKey, src: '' });
      });

    return () => {
      active = false;
      if (objectUrl) {
        URL.revokeObjectURL(objectUrl);
      }
    };
  }, [photoKey, user?.profilePhotoUrl]);

  const profilePhotoSrc = photoKey && photoState.key === photoKey ? photoState.src : '';

  const login = useCallback(async (credentials) => {
    setSessionNotice('');
    const response = await authService.login(credentials);
    const accessToken = response?.data?.accessToken;
    const loggedInUser = response?.data?.user;

    if (!accessToken || !loggedInUser) {
      throw new Error(i18n.t('auth.login.errors.unexpected'));
    }

    localStorage.setItem(STORAGE_KEYS.TOKEN, accessToken);
    localStorage.setItem(STORAGE_KEYS.USER, JSON.stringify(loggedInUser));
    setToken(accessToken);
    setUser(loggedInUser);
    return loggedInUser;
  }, []);

  const register = useCallback(async (payload, photoFile = null) => {
    return authService.register(payload, photoFile);
  }, []);

  const updateStoredUser = useCallback((updatedUser) => {
    setUser(updatedUser);
    localStorage.setItem(STORAGE_KEYS.USER, JSON.stringify(updatedUser));
  }, []);

  const logout = useCallback(() => {
    clearSession('');
  }, [clearSession]);

  const value = useMemo(
    () => ({
      token,
      user,
      profilePhotoSrc,
      isAuthenticated: Boolean(token && user),
      initializing,
      sessionNotice,
      clearSessionNotice: () => setSessionNotice(''),
      login,
      register,
      logout,
      updateStoredUser,
    }),
    [token, user, profilePhotoSrc, initializing, sessionNotice, login, register, logout, updateStoredUser]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

