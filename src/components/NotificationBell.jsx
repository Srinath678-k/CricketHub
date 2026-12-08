import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Bell, CheckCheck, Settings } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useNotifications } from '../context/NotificationContext';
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
  const { notifications, unreadCount, markRead, markAllRead } = useNotifications();
  const [open, setOpen] = useState(false);
  const containerRef = useRef(null);
  const navigate = useNavigate();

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
        await markRead(item.id);
      } catch {
        // Ignore read error on navigation
      }
    }
    setOpen(false);
    navigate(resolveNotificationTarget(item));
  };

  const handleMarkAllRead = async () => {
    try {
      await markAllRead();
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
