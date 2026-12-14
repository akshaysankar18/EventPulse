import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { authService } from '../services/authService';
import { supabase } from '../services/supabaseClient';
import { User, UserRole } from '../types';

export class RoleMismatchError extends Error {
  public readonly user: User;
  public readonly accessToken: string;

  constructor(message: string, user: User, accessToken: string) {
    super(message);
    this.name = 'RoleMismatchError';
    this.user = user;
    this.accessToken = accessToken;
  }
}

interface AuthContextValue {
  user: User | null;
  loading: boolean;
  login: (email: string, password: string, expectedRole?: UserRole) => Promise<User>;
  loginWithSupabase: (payload: {
    accessToken: string;
    role?: UserRole;
    organization?: string;
    expectedRole?: UserRole;
  }) => Promise<User>;
  acceptAuthenticatedSession: (accessToken: string, user: User) => User;
  register: (payload: {
    fullName: string;
    email: string;
    password: string;
    organization?: string;
    phone?: string;
    bio?: string;
    role?: UserRole;
  }) => Promise<User>;
  logout: () => void;
  refreshUser: () => Promise<void>;
  setUser: React.Dispatch<React.SetStateAction<User | null>>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

const TOKEN_KEY = 'eventpulse_token';
const USER_KEY = 'eventpulse_user';

function readStoredUser(): User | null {
  try {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? (JSON.parse(raw) as User) : null;
  } catch {
    return null;
  }
}

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUserState] = useState<User | null>(() => {
    const token = localStorage.getItem(TOKEN_KEY);
    return token ? readStoredUser() : null;
  });
  const [loading, setLoading] = useState<boolean>(true);

  const setUser: React.Dispatch<React.SetStateAction<User | null>> = useCallback((value) => {
    setUserState((prev) => {
      const next = typeof value === 'function' ? value(prev) : value;
      if (next) {
        localStorage.setItem(USER_KEY, JSON.stringify(next));
      } else {
        localStorage.removeItem(USER_KEY);
      }
      return next;
    });
  }, []);

  const refreshUser = useCallback(async () => {
    const token = localStorage.getItem(TOKEN_KEY);
    if (!token) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      const me = await authService.getMe();
      setUser(me);
    } catch {
      localStorage.removeItem(TOKEN_KEY);
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, [setUser]);

  useEffect(() => {
    refreshUser();
  }, [refreshUser]);

  const acceptAuthenticatedSession = useCallback(
    (accessToken: string, authenticatedUser: User): User => {
      localStorage.setItem(TOKEN_KEY, accessToken);
      setUser(authenticatedUser);
      return authenticatedUser;
    },
    [setUser]
  );

  const login = async (email: string, password: string, expectedRole?: UserRole): Promise<User> => {
    const res = await authService.login({ email, password });
    if (expectedRole === 'ORGANIZER' && res.user.role !== 'ORGANIZER') {
      throw new Error(
        `Account ${res.user.email} has the ${res.user.role} role, not ORGANIZER. Switch to Participant Login or register a new Organizer account.`
      );
    }
    return acceptAuthenticatedSession(res.accessToken, res.user);
  };

  const loginWithSupabase = async (payload: {
    accessToken: string;
    role?: UserRole;
    organization?: string;
    expectedRole?: UserRole;
  }): Promise<User> => {
    const res = await authService.authenticateWithSupabase({
      accessToken: payload.accessToken,
      role: payload.role,
      organization: payload.organization,
    });
    if (payload.expectedRole === 'ORGANIZER' && res.user.role !== 'ORGANIZER') {
      throw new RoleMismatchError(
        `Account ${res.user.email} has the ${res.user.role} role, not ORGANIZER. Switch to Participant Login or continue to the Participant Portal.`,
        res.user,
        res.accessToken
      );
    }
    return acceptAuthenticatedSession(res.accessToken, res.user);
  };

  const register = async (payload: {
    fullName: string;
    email: string;
    password: string;
    organization?: string;
    phone?: string;
    bio?: string;
    role?: UserRole;
  }): Promise<User> => {
    const res = await authService.register(payload);
    return acceptAuthenticatedSession(res.accessToken, res.user);
  };

  const logout = () => {
    localStorage.removeItem(TOKEN_KEY);
    setUser(null);
    supabase?.auth.signOut({ scope: 'local' }).catch(() => undefined);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        login,
        loginWithSupabase,
        acceptAuthenticatedSession,
        register,
        logout,
        refreshUser,
        setUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return ctx;
}
