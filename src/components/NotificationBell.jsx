import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Bell, CheckCheck, Settings } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import {
  fetchNotificationsApi,
  fetchUnreadCountApi,
  markAllNotificationsReadApi,
  markNotificationReadApi,
} from '../services/api/notificationsApi';
import { subscribeToUserNotifications } from '../services/liveSocketService';
import '../styles/notifications.css';

function resolveNotificationTarget(item) {
  if (item?.targetLink) return item.targetLink;
  if (item?.relatedMatchId) return `/matches/${item.relatedMatchId}/live`;
  if (item?.relatedTeamId) return `/teams/${item.relatedTeamId}`;
  if (item?.relatedPlayerId) return `/players/${item.relatedPlayerId}`;
  return '/notifications';
}

export default function NotificationBell() {
  const { isAuthenticated } = useAuth();
  const [open, setOpen] = useState(false);
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const containerRef = useRef(null);
  const navigate = useNavigate();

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
      // Keep current state on transient network error
    }
  }, [isAuthenticated]);

  useEffect(() => {
    loadNotifications();
  }, [loadNotifications]);

  useEffect(() => {
    if (!isAuthenticated) return undefined;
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
    return () => unsubscribe();
  }, [isAuthenticated, loadNotifications]);

  useEffect(() => {
    const handleRefresh = () => loadNotifications();
    window.addEventListener('crickethub:notifications-updated', handleRefresh);
    return () => window.removeEventListener('crickethub:notifications-updated', handleRefresh);
  }, [loadNotifications]);

  useEffect(() => {
    const handleOutsideClick = (event) => {
      if (containerRef.current && !containerRef.current.contains(event.target)) {
        setOpen(false);
      }
    };
    document.addEventListener('mousedown', handleOutsideClick);
    return () => document.removeEventListener('mousedown', handleOutsideClick);
  }, []);

  const handleItemClick = async (item) => {
    if (!item.read) {
      try {
        await markNotificationReadApi(item.id);
        setNotifications((prev) =>
          prev.map((n) => (n.id === item.id ? { ...n, read: true } : n))
        );
        setUnreadCount((prev) => Math.max(0, prev - 1));
      } catch {
        // Ignore read error on navigation
      }
    }
    setOpen(false);
    navigate(resolveNotificationTarget(item));
  };

  const handleMarkAllRead = async () => {
    try {
      await markAllNotificationsReadApi();
      setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
      setUnreadCount(0);
      window.dispatchEvent(new CustomEvent('crickethub:notifications-updated'));
    } catch {
      // Ignore transient error
    }
  };

  return (
    <div className="notif-dropdown-wrap" ref={containerRef}>
      <button
        type="button"
        className="nav-icon-btn"
        onClick={() => setOpen((prev) => !prev)}
        aria-label={`Notifications (${unreadCount} unread)`}
        aria-expanded={open}
        title="Notifications"
      >
        <Bell size={18} />
        {unreadCount > 0 && (
          <span className="nav-badge-count">{unreadCount > 9 ? '9+' : unreadCount}</span>
        )}
      </button>

      {open && (
        <div className="notif-dropdown" role="dialog" aria-label="Recent Notifications">
          <div className="notif-dropdown__header">
            <span>Notifications ({unreadCount} unread)</span>
            {unreadCount > 0 && (
              <button
                type="button"
                className="auth-link"
                onClick={handleMarkAllRead}
                style={{ fontSize: '0.78rem', display: 'inline-flex', alignItems: 'center', gap: '0.25rem' }}
              >
                <CheckCheck size={14} /> Mark all read
              </button>
            )}
          </div>

          <div className="notif-dropdown__list">
            {!isAuthenticated ? (
              <p className="team-card__summary" style={{ padding: '1rem' }}>
                Sign in to receive real-time match, wicket, and team alerts.
              </p>
            ) : notifications.length === 0 ? (
              <p className="team-card__summary" style={{ padding: '1rem' }}>
                No notifications yet.
              </p>
            ) : (
              notifications.slice(0, 6).map((item) => (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => handleItemClick(item)}
                  className={`notif-dropdown__item ${
                    !item.read ? 'notif-dropdown__item--unread' : ''
                  }`}
                >
                  <span className="notif-dropdown__title">{item.title}</span>
                  <span className="notif-dropdown__desc">{item.message || item.description}</span>
                </button>
              ))
            )}
          </div>

          <div className="notif-dropdown__footer" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <Link
              to="/notifications"
              className="auth-link"
              onClick={() => setOpen(false)}
            >
              View All
            </Link>
            {isAuthenticated && (
              <Link
                to="/dashboard/notification-settings"
                className="auth-link"
                onClick={() => setOpen(false)}
                style={{ display: 'inline-flex', alignItems: 'center', gap: '0.25rem' }}
              >
                <Settings size={13} /> Preferences
              </Link>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
