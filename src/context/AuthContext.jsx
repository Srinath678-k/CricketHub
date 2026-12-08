import { createContext, useContext, useEffect, useState } from 'react';
import { setBearerToken } from '../services/apiClient';
import { disconnectUserNotifications } from '../services/liveSocketService';
import {
  fetchCurrentUser,
  loginUser,
  logoutUser,
  registerUser,
  requestLoginOtpApi,
  requestMigrationOtpApi,
  requestRegistrationOtpApi,
  verifyLoginOtpApi,
  verifyMigrationOtpApi,
  verifyRegistrationOtpApi,
} from '../services/api/authApi';

const AuthContext = createContext(null);

function extractApiError(error, fallbackMessage) {
  return {
    message: error.normalizedMessage || fallbackMessage,
    fieldErrors: error.fieldErrors || {},
  };
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [isLoading, setIsLoading] = useState(true);

  const refreshUser = async () => {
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

  const applyAuthSession = (response) => {
    const payload = response?.data;
    if (payload?.accessToken) {
      setBearerToken(payload.accessToken);
    }
    setUser(payload?.user || null);
    return {
      ok: true,
      message: response?.message || 'Authenticated successfully.',
      user: payload?.user || null,
    };
  };

  const requestLoginOtp = async (payload) => {
    try {
      const response = await requestLoginOtpApi(payload);
      return { ok: true, data: response?.data || null, message: response?.message };
    } catch (error) {
      return {
        ok: false,
        ...extractApiError(error, 'Could not send OTP. Please try again.'),
      };
    }
  };

  const verifyLoginOtp = async (payload) => {
    try {
      const response = await verifyLoginOtpApi(payload);
      return applyAuthSession(response);
    } catch (error) {
      return {
        ok: false,
        ...extractApiError(error, 'Invalid or expired OTP.'),
      };
    }
  };

  const requestRegistrationOtp = async (payload) => {
    try {
      const response = await requestRegistrationOtpApi(payload);
      return { ok: true, data: response?.data || null, message: response?.message };
    } catch (error) {
      return {
        ok: false,
        ...extractApiError(error, 'Could not send verification OTP. Please check your details.'),
      };
    }
  };

  const verifyRegistrationOtp = async (payload) => {
    try {
      const response = await verifyRegistrationOtpApi(payload);
      return applyAuthSession(response);
    } catch (error) {
      return {
        ok: false,
        ...extractApiError(error, 'OTP verification failed. Please try again.'),
      };
    }
  };

  const requestMigrationOtp = async (payload) => {
    try {
      const response = await requestMigrationOtpApi(payload);
      return { ok: true, data: response?.data || null, message: response?.message };
    } catch (error) {
      return {
        ok: false,
        ...extractApiError(error, 'Could not verify existing credentials or send OTP.'),
      };
    }
  };

  const verifyMigrationOtp = async (payload) => {
    try {
      const response = await verifyMigrationOtpApi(payload);
      return applyAuthSession(response);
    } catch (error) {
      return {
        ok: false,
        ...extractApiError(error, 'Account migration verification failed.'),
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
        canScore:
          user?.accountRole === 'ADMIN' ||
          user?.accountRole === 'CAPTAIN' ||
          user?.accountRole === 'SCORER',
        isLoading,
        login,
        register,
        requestLoginOtp,
        verifyLoginOtp,
        requestRegistrationOtp,
        verifyRegistrationOtp,
        requestMigrationOtp,
        verifyMigrationOtp,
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
