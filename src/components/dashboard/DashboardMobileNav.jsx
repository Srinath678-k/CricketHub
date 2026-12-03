import { useEffect, useState } from 'react';
import { NavLink, useLocation, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Bell,
  Calendar,
  Heart,
  History,
  Home,
  LayoutDashboard,
  LogOut,
  Menu,
  Radio,
  Settings,
  Shield,
  SlidersHorizontal,
  Trophy,
  User,
  Users,
  X,
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { fetchUnreadCountApi } from '../../services/api/notificationsApi';
import { getInitials } from '../../utils/cricketConstants';
import '../../styles/responsive.css';
import '../../styles/dashboard.css';

const PRIMARY_ITEMS = [
  { label: 'Home', to: '/', icon: Home, end: true },
  { label: 'Dashboard', to: '/dashboard', icon: LayoutDashboard, end: true },
  { label: 'Matches', to: '/matches', icon: Calendar },
  { label: 'Alerts', to: '/notifications', icon: Bell, showBadge: true },
];

const MORE_ITEMS = [
  { label: 'My Profile', to: '/dashboard/profile', icon: User },
  { label: 'Player Statistics', to: '/dashboard/statistics', icon: BarChart3 },
  { label: 'My Teams', to: '/dashboard/teams', icon: Users },
  { label: 'Cricket Feed', to: '/dashboard/feed', icon: Radio },
  { label: 'Favorites', to: '/dashboard/favorites/teams', icon: Heart },
  { label: 'Activity History', to: '/dashboard/activity', icon: History },
  { label: 'Tournaments', to: '/tournaments', icon: Trophy },
  { label: 'Personalization', to: '/dashboard/personalization', icon: SlidersHorizontal },
  { label: 'Settings', to: '/dashboard/settings', icon: Settings },
];

export default function DashboardMobileNav() {
  const { user, isAdmin, logout } = useAuth();
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const [moreOpen, setMoreOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);

  useEffect(() => {
    setMoreOpen(false);
  }, [pathname]);

  useEffect(() => {
    let active = true;
    fetchUnreadCountApi()
      .then((count) => {
        if (active) setUnreadCount(Number(count) || 0);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [pathname]);

  useEffect(() => {
    if (!moreOpen) return undefined;
    const onKeyDown = (event) => {
      if (event.key === 'Escape') {
        setMoreOpen(false);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [moreOpen]);

  const drawerItems = isAdmin
    ? [...MORE_ITEMS, { label: 'Admin Console', to: '/admin', icon: Shield }]
    : MORE_ITEMS;

  const displayName = user?.fullName?.trim() || 'CricketHub Player';

  const handleLogout = async () => {
    setMoreOpen(false);
    await logout();
    navigate('/login');
  };

  return (
    <>
      {moreOpen && (
        <div
          className="dash-more-backdrop"
          onClick={() => setMoreOpen(false)}
          aria-hidden="true"
        />
      )}

      {moreOpen && (
        <div
          id="dashboard-more-drawer"
          className="dash-more-drawer"
          role="dialog"
          aria-modal="true"
          aria-label="Dashboard navigation menu"
        >
          <div className="dash-more-drawer__header">
            <div className="dash-more-drawer__user">
              <span className="dash-header__avatar" aria-hidden="true">
                {user?.avatarUrl ? (
                  <img src={user.avatarUrl} alt="" />
                ) : (
                  getInitials(displayName)
                )}
              </span>
              <div className="dash-more-drawer__user-meta">
                <strong className="dash-more-drawer__name">{displayName}</strong>
                <span className="dash-more-drawer__role">
                  {user?.accountRole || 'PLAYER'}
                </span>
              </div>
            </div>

            <button
              type="button"
              className="dash-more-drawer__close"
              onClick={() => setMoreOpen(false)}
              aria-label="Close more menu"
            >
              <X size={20} />
            </button>
          </div>

          <nav className="dash-more-grid" aria-label="More Dashboard Sections">
            {drawerItems.map(({ label, to, icon: Icon }) => (
              <NavLink
                key={to}
                to={to}
                onClick={() => setMoreOpen(false)}
                className={({ isActive }) =>
                  `dash-more-item ${isActive ? 'dash-more-item--active' : ''}`
                }
              >
                <Icon size={18} aria-hidden="true" />
                <span>{label}</span>
              </NavLink>
            ))}
          </nav>

          <button
            type="button"
            className="dash-more-logout"
            onClick={handleLogout}
          >
            <LogOut size={18} aria-hidden="true" />
            <span>Logout</span>
          </button>
        </div>
      )}

      <nav className="mobile-bottom-nav" aria-label="Dashboard Mobile Navigation">
        {PRIMARY_ITEMS.map(({ label, to, icon: Icon, end, showBadge }) => (
          <NavLink
            key={to}
            to={to}
            end={end}
            className={({ isActive }) =>
              `mobile-bottom-nav__item ${isActive ? 'mobile-bottom-nav__item--active' : ''}`
            }
          >
            <span className="mobile-bottom-nav__icon-wrap">
              <Icon size={20} strokeWidth={2.1} aria-hidden="true" />
              {showBadge && unreadCount > 0 && (
                <span className="mobile-bottom-nav__badge" aria-label={`${unreadCount} unread notifications`}>
                  {unreadCount > 99 ? '99+' : unreadCount}
                </span>
              )}
            </span>
            <span className="mobile-bottom-nav__label">{label}</span>
          </NavLink>
        ))}

        <button
          type="button"
          className={`mobile-bottom-nav__item ${moreOpen ? 'mobile-bottom-nav__item--active' : ''}`}
          aria-expanded={moreOpen}
          aria-controls="dashboard-more-drawer"
          onClick={() => setMoreOpen((prev) => !prev)}
        >
          <span className="mobile-bottom-nav__icon-wrap">
            <Menu size={20} strokeWidth={2.1} aria-hidden="true" />
          </span>
          <span className="mobile-bottom-nav__label">More</span>
        </button>
      </nav>
    </>
  );
}
