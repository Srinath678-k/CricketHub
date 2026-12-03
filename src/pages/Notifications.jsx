import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertCircle,
  ArrowUpRight,
  Bell,
  Check,
  CheckCheck,
  Radio,
  Settings,
  Trash2,
} from 'lucide-react';
import SectionTitle from '../components/SectionTitle';
import LoadingSkeleton from '../components/LoadingSkeleton';
import { useAuth } from '../context/AuthContext';
import {
  PHASE15_NOTIFICATION_TYPES,
  deleteNotificationApi,
  fetchNotificationsApi,
  markAllNotificationsReadApi,
  markNotificationReadApi,
} from '../services/api/notificationsApi';
import { subscribeToUserNotifications } from '../services/liveSocketService';
import '../styles/notifications.css';

function resolveTargetLink(item) {
  if (item.targetLink) return item.targetLink;
  if (item.relatedMatchId) return `/matches/${item.relatedMatchId}/live`;
  if (item.relatedTeamId) return `/teams/${item.relatedTeamId}`;
  if (item.relatedPlayerId) return `/players/${item.relatedPlayerId}`;
  if ((item.notificationType || item.category) === 'COMMUNITY_INTERACTION') return '/dashboard/feed';
  if ((item.notificationType || item.category) === 'TOURNAMENT_UPDATE') return '/tournaments';
  return null;
}

export default function Notifications() {
  const { isAuthenticated } = useAuth();
  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('All');
  const [socketState, setSocketState] = useState('connecting');

  const loadNotifications = useCallback(async () => {
    if (!isAuthenticated) {
      setLoading(false);
      setNotifications([]);
      return;
    }
    setLoading(true);
    setError('');
    try {
      const list = await fetchNotificationsApi();
      setNotifications(Array.isArray(list) ? list : []);
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to load notifications.');
      setNotifications([]);
    } finally {
      setLoading(false);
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
      },
      (state) => setSocketState(state)
    );
    return () => unsubscribe();
  }, [isAuthenticated]);

  const unreadCount = useMemo(
    () => notifications.filter((n) => !n.read).length,
    [notifications]
  );

  const filtered = useMemo(() => {
    if (categoryFilter === 'All') return notifications;
    return notifications.filter(
      (n) => (n.notificationType || n.category) === categoryFilter
    );
  }, [notifications, categoryFilter]);

  const handleMarkRead = async (id) => {
    try {
      await markNotificationReadApi(id);
      setNotifications((prev) =>
        prev.map((n) => (n.id === id ? { ...n, read: true } : n))
      );
      window.dispatchEvent(new CustomEvent('crickethub:notifications-updated'));
    } catch (err) {
      setError(err.normalizedMessage || 'Failed to update notification.');
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await markAllNotificationsReadApi();
      setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
      window.dispatchEvent(new CustomEvent('crickethub:notifications-updated'));
    } catch (err) {
      setError(err.normalizedMessage || 'Failed to mark all as read.');
    }
  };

  const handleDelete = async (id) => {
    try {
      await deleteNotificationApi(id);
      setNotifications((prev) => prev.filter((n) => n.id !== id));
      window.dispatchEvent(new CustomEvent('crickethub:notifications-updated'));
    } catch (err) {
      setError(err.normalizedMessage || 'Failed to delete notification.');
    }
  };

  return (
    <>
      <section className="page-header">
        <div className="container">
          <SectionTitle
            eyebrow="Real-Time Alerts"
            title="Notification Center"
            subtitle={`Live wicket, boundary, milestone, match reminder, and favorite team/player alerts. Unread: ${unreadCount}`}
            action={
              <div style={{ display: 'flex', gap: '0.6rem', flexWrap: 'wrap' }}>
                {isAuthenticated && (
                  <Link to="/dashboard/notification-settings" className="btn btn-secondary">
                    <Settings size={16} /> Preferences
                  </Link>
                )}
                {unreadCount > 0 && (
                  <button
                    type="button"
                    className="btn btn-primary"
                    onClick={handleMarkAllRead}
                  >
                    <CheckCheck size={17} /> Mark All as Read
                  </button>
                )}
              </div>
            }
          />
        </div>
      </section>

      <section className="section">
        <div className="container" style={{ maxWidth: '960px' }}>
          {!isAuthenticated ? (
            <div className="empty-state">
              <div className="empty-state__icon">
                <Bell size={26} />
              </div>
              <h2 className="empty-state__title">Sign in to view your notifications</h2>
              <p className="empty-state__desc">
                Personal match alerts, reminders, and favorite team updates require authentication.
              </p>
              <Link to="/login" className="btn btn-primary">
                Sign In
              </Link>
            </div>
          ) : (
            <>
              {error && (
                <div className="auth-alert auth-alert--error" role="alert">
                  <AlertCircle size={18} className="auth-alert__icon" />
                  <span>{error}</span>
                </div>
              )}

              <div
                className="teams-toolbar"
                style={{
                  flexDirection: 'row',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  flexWrap: 'wrap',
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', flexWrap: 'wrap' }}>
                  <label htmlFor="notif-category-filter" className="form-field__label">
                    Filter by Category:
                  </label>
                  <select
                    id="notif-category-filter"
                    value={categoryFilter}
                    onChange={(e) => setCategoryFilter(e.target.value)}
                    className="teams-filter-select"
                  >
                    <option value="All">All Categories ({notifications.length})</option>
                    {PHASE15_NOTIFICATION_TYPES.map((cat) => (
                      <option key={cat.value} value={cat.value}>
                        {cat.label}
                      </option>
                    ))}
                  </select>
                </div>

                <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                  <span className="dash-badge dash-badge--neutral" style={{ display: 'inline-flex', alignItems: 'center', gap: '0.3rem' }}>
                    <Radio size={13} /> {socketState === 'connected' ? 'Live' : 'Reconnecting'}
                  </span>
                  <span className="dash-badge">{unreadCount} Unread</span>
                </div>
              </div>

              {loading ? (
                <LoadingSkeleton count={3} />
              ) : filtered.length === 0 ? (
                <div className="empty-state">
                  <div className="empty-state__icon">
                    <Bell size={26} />
                  </div>
                  <h2 className="empty-state__title">No notifications</h2>
                  <p className="empty-state__desc">
                    You are all caught up! No notifications found for this category.
                  </p>
                </div>
              ) : (
                <div className="notif-page-list">
                  {filtered.map((item) => {
                    const link = resolveTargetLink(item);
                    const catLabel =
                      PHASE15_NOTIFICATION_TYPES.find(
                        (t) => t.value === (item.notificationType || item.category)
                      )?.label || item.category;

                    return (
                      <article
                        key={item.id}
                        className={`notif-card ${!item.read ? 'notif-card--unread' : ''}`}
                      >
                        <div className="notif-card__body">
                          <div className="notif-card__meta">
                            <span className="dash-badge dash-badge--neutral">{catLabel}</span>
                            <span>
                              {item.createdAt ? new Date(item.createdAt).toLocaleString() : ''}
                            </span>
                            {!item.read && <span className="dash-badge">Unread</span>}
                          </div>
                          <h2 className="notif-card__title">{item.title}</h2>
                          <p className="notif-card__desc">{item.message || item.description}</p>
                        </div>

                        <div className="notif-card__actions">
                          {link && (
                            <Link
                              to={link}
                              className="btn btn-outline-accent"
                              onClick={() => !item.read && handleMarkRead(item.id)}
                            >
                              Open <ArrowUpRight size={14} />
                            </Link>
                          )}

                          {!item.read && (
                            <button
                              type="button"
                              className="btn btn-secondary"
                              onClick={() => handleMarkRead(item.id)}
                            >
                              <Check size={14} /> Mark Read
                            </button>
                          )}

                          <button
                            type="button"
                            className="btn btn-ghost"
                            onClick={() => handleDelete(item.id)}
                            aria-label={`Delete notification ${item.title}`}
                          >
                            <Trash2 size={15} />
                          </button>
                        </div>
                      </article>
                    );
                  })}
                </div>
              )}
            </>
          )}
        </div>
      </section>
    </>
  );
}
