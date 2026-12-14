import React, { createContext, useContext, useEffect, useState } from 'react';
import { apiClient } from '../api/client';
import { AuthResponse, UserSummary } from '../types';

interface AuthContextValue {
  user: UserSummary | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<UserSummary>;
  register: (payload: Record<string, unknown>) => Promise<UserSummary>;
  logout: () => void;
  refreshUser: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<UserSummary | null>(() => {
    const raw = localStorage.getItem('cp_user');
    if (!raw) return null;
    try {
      return JSON.parse(raw) as UserSummary;
    } catch {
      return null;
    }
  });
  const [loading, setLoading] = useState<boolean>(true);

  const refreshUser = async () => {
    const token = localStorage.getItem('cp_access_token');
    if (!token) {
      setLoading(false);
      return;
    }
    try {
      const res = await apiClient.get<UserSummary>('/auth/me');
      setUser(res.data);
      localStorage.setItem('cp_user', JSON.stringify(res.data));
    } catch {
      localStorage.removeItem('cp_access_token');
      localStorage.removeItem('cp_refresh_token');
      localStorage.removeItem('cp_user');
      setUser(null);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void refreshUser();
  }, []);

  const persistAuth = (data: AuthResponse) => {
    localStorage.setItem('cp_access_token', data.accessToken);
    localStorage.setItem('cp_refresh_token', data.refreshToken);
    localStorage.setItem('cp_user', JSON.stringify(data.user));
    setUser(data.user);
    return data.user;
  };

  const login = async (email: string, password: string) => {
    const res = await apiClient.post<AuthResponse>('/auth/login', { email, password });
    return persistAuth(res.data);
  };

  const register = async (payload: Record<string, unknown>) => {
    const res = await apiClient.post<AuthResponse>('/auth/register', payload);
    return persistAuth(res.data);
  };

  const logout = () => {
    localStorage.removeItem('cp_access_token');
    localStorage.removeItem('cp_refresh_token');
    localStorage.removeItem('cp_user');
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout, refreshUser }}>
      {children}
    </AuthContext.Provider>
  );
};

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
