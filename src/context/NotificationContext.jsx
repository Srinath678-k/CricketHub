import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { useAuth } from './AuthContext';
import {
  fetchNotificationsApi,
  fetchUnreadCountApi,
  markAllNotificationsReadApi,
  markNotificationReadApi,
} from '../services/api/notificationsApi';
import {
  disconnectUserNotifications,
  subscribeToUserNotifications,
} from '../services/liveSocketService';

const NotificationContext = createContext(null);

export function NotificationProvider({ children }) {
  const { isAuthenticated, user } = useAuth();
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);

  const loadNotifications = useCallback(async () => {
    if (!isAuthenticated) {
      setNotifications([]);
      setUnreadCount(0);
      return;
    }
    try {
      const [list, count] = await Promise.all([
        fetchNotificationsApi(),
        fetchUnreadCountApi(),
      ]);
      setNotifications(Array.isArray(list) ? list : []);
      setUnreadCount(typeof count === 'number' ? count : 0);
    } catch {
      // Preserve current state on transient network error
    }
  }, [isAuthenticated]);

  useEffect(() => {
    loadNotifications();
  }, [loadNotifications, user?.id]);

  useEffect(() => {
    if (!isAuthenticated) {
      disconnectUserNotifications();
      setNotifications([]);
      setUnreadCount(0);
      return undefined;
    }

    const unsubscribe = subscribeToUserNotifications(
      (incoming) => {
        if (!incoming?.id) return;
        setNotifications((prev) => {
          if (prev.some((n) => n.id === incoming.id)) return prev;
          return [incoming, ...prev];
        });
        if (!incoming.read) {
          setUnreadCount((prev) => prev + 1);
        }
      },
      (status) => {
        if (status === 'connected') {
          loadNotifications();
        }
      }
    );

    return () => {
      unsubscribe();
    };
  }, [isAuthenticated, user?.id, loadNotifications]);

  useEffect(() => {
    const handleRefresh = () => loadNotifications();
    window.addEventListener('crickethub:notifications-updated', handleRefresh);
    return () => window.removeEventListener('crickethub:notifications-updated', handleRefresh);
  }, [loadNotifications]);

  const markRead = useCallback(async (id) => {
    await markNotificationReadApi(id);
    setNotifications((prev) =>
      prev.map((n) => (n.id === id ? { ...n, read: true } : n))
    );
    setUnreadCount((prev) => Math.max(0, prev - 1));
  }, []);

  const markAllRead = useCallback(async () => {
    await markAllNotificationsReadApi();
    setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
    setUnreadCount(0);
  }, []);

  return (
    <NotificationContext.Provider
      value={{
        notifications,
        unreadCount,
        loadNotifications,
        markRead,
        markAllRead,
      }}
    >
      {children}
    </NotificationContext.Provider>
  );
}

export function useNotifications() {
  const ctx = useContext(NotificationContext);
  if (!ctx) {
    throw new Error('useNotifications must be used within a NotificationProvider');
  }
  return ctx;
}
