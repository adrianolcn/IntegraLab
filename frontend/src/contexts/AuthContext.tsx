import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { api, ApiError, type UserDto } from '../lib/api';

interface AuthContextType {
  user: UserDto | null;
  token: string | null;
  login: (token: string, user: UserDto) => void;
  logout: () => Promise<void>;
  isLoading: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<UserDto | null>(null);
  const [token, setToken] = useState<string | null>(localStorage.getItem('integralab-token'));
  const [isLoading, setIsLoading] = useState(true);

  const clearSession = useCallback(() => {
    localStorage.removeItem('integralab-token');
    setToken(null);
    setUser(null);
  }, []);

  const logout = async () => {
    clearSession();
    if (token) {
      try { await api.logout(token); } catch (error) { console.error("Server logout could not be confirmed", error); }
    }
  };

  useEffect(() => {
    window.addEventListener("integralab:unauthorized", clearSession);
    return () => window.removeEventListener("integralab:unauthorized", clearSession);
  }, [clearSession]);

  useEffect(() => {
    let cancelled = false;
    async function loadUser() {
      if (token) {
        try {
          const userData = await api.getMe(token);
          if (!cancelled && localStorage.getItem('integralab-token') === token) setUser(userData);
        } catch (error) {
          if (error instanceof ApiError && error.status === 401) clearSession();
          else console.error("Unable to load account", error);
        }
      }
      if (!cancelled) setIsLoading(false);
    }
    loadUser();
    return () => { cancelled = true; };
  }, [token, clearSession]);

  const login = (newToken: string, newUser: UserDto) => {
    localStorage.setItem('integralab-token', newToken);
    setToken(newToken);
    setUser(newUser);
  };

  return (
    <AuthContext.Provider value={{ user, token, login, logout, isLoading }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
