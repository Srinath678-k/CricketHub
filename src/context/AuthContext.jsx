import { createContext, useContext, useEffect, useState } from 'react';
import { hydrateBearerToken, setBearerToken } from '../services/apiClient';
import { disconnectUserNotifications } from '../services/liveSocketService';
import { useToast } from './ToastContext';
import {
  fetchCurrentUser,
  loginUser,
  logoutUser,
  registerUser,
} from '../services/api/authApi';

const AuthContext = createContext(null);
const DEMO_EMAIL = (import.meta.env.VITE_DEMO_EMAIL || '').trim();
const DEMO_PASSWORD = import.meta.env.VITE_DEMO_PASSWORD || '';
const IS_DEMO_CONFIGURED = Boolean(DEMO_EMAIL && DEMO_PASSWORD);

function extractApiError(error, fallbackMessage) {
  return {
    message: error.normalizedMessage || fallbackMessage,
    fieldErrors: error.fieldErrors || {},
  };
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const toast = useToast();

  const refreshUser = async () => {
    hydrateBearerToken();
    try {
      const response = await fetchCurrentUser();
      setUser(response?.data || null);
    } catch {
      setUser(null);
      setBearerToken(null);
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    refreshUser();

    const handleUnauthorized = () => {
      disconnectUserNotifications();
      setUser(null);
      setBearerToken(null);
    };

    window.addEventListener('crickethub:unauthorized', handleUnauthorized);
    return () =>
      window.removeEventListener('crickethub:unauthorized', handleUnauthorized);
  }, []);

  const login = async ({ email, password }) => {
    try {
      const response = await loginUser({ email, password });
      const payload = response?.data;
      if (payload?.accessToken) {
        setBearerToken(payload.accessToken);
      }
      setUser(payload?.user || null);
      return { ok: true, user: payload?.user || null };
    } catch (error) {
      return {
        ok: false,
        ...extractApiError(error, 'Invalid email or password.'),
      };
    }
  };

  const loginAsDemo = async () => {
    if (!IS_DEMO_CONFIGURED) {
      return { ok: false, message: 'Demo account is not configured.' };
    }
    const result = await login({ email: DEMO_EMAIL, password: DEMO_PASSWORD });
    if (result.ok) {
      toast?.showToast?.('Signed in as Demo User.', 'success');
    } else {
      toast?.showToast?.(result.message || 'Demo login failed.', 'error');
    }
    return result;
  };

  const register = async (formData) => {
    try {
      const response = await registerUser(formData);
      return {
        ok: true,
        message: response?.message || 'Account registered successfully.',
        user: response?.data || null,
      };
    } catch (error) {
      return {
        ok: false,
        ...extractApiError(error, 'Registration failed. Please check your details.'),
      };
    }
  };

  const logout = async () => {
    try {
      await logoutUser();
    } catch {
      // Clear client state even if backend is unreachable
    } finally {
      disconnectUserNotifications();
      setBearerToken(null);
      setUser(null);
    }
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: Boolean(user),
        isAdmin: user?.accountRole === 'ADMIN',
        isCaptain: user?.accountRole === 'CAPTAIN' || user?.accountRole === 'ADMIN',
        isOrganizer: user?.accountRole === 'ORGANIZER' || user?.accountRole === 'ADMIN',
        isScorer: user?.accountRole === 'SCORER' || user?.accountRole === 'ADMIN',
        isCaptainOf: (team) => {
          if (!user || !team) return false;
          if (user.accountRole === 'ADMIN') return true;
          return (
            (team.captainName && team.captainName === user.fullName) ||
            (team.captainId && team.captainId === user.id)
          );
        },
        isOrganizerOf: (tournament) => {
          if (!user || !tournament) return false;
          if (user.accountRole === 'ADMIN') return true;
          return Boolean(
            tournament.organizerId && Number(tournament.organizerId) === Number(user.id)
          );
        },
        canScore:
          user?.accountRole === 'ADMIN' ||
          user?.accountRole === 'CAPTAIN' ||
          user?.accountRole === 'SCORER',
        isLoading,
        isDemoConfigured: IS_DEMO_CONFIGURED,
        isDemoUser: Boolean(
          user && DEMO_EMAIL && user.email?.toLowerCase() === DEMO_EMAIL.toLowerCase()
        ),
        login,
        loginAsDemo,
        register,
        logout,
        refreshUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
