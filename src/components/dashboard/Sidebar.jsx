import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Bell,
  Heart,
  History,
  LayoutDashboard,
  LogOut,
  Radio,
  Search,
  Settings,
  Shield,
  SlidersHorizontal,
  Trophy,
  User,
  Users,
  X,
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import '../../styles/dashboard.css';

const SIDEBAR_ITEMS = [
  { label: 'Overview', to: '/dashboard', icon: LayoutDashboard, end: true },
  { label: 'Cricket Feed', to: '/dashboard/feed', icon: Radio },
  { label: 'My Profile', to: '/dashboard/profile', icon: User },
  { label: 'Favorites', to: '/dashboard/favorites/teams', icon: Heart },
  { label: 'Activity History', to: '/dashboard/activity', icon: History },
  { label: 'Statistics', to: '/dashboard/statistics', icon: BarChart3 },
  { label: 'My Teams', to: '/dashboard/teams', icon: Users },
  { label: 'Global Search', to: '/search', icon: Search },
  { label: 'Notifications', to: '/notifications', icon: Bell },
  { label: 'Alert Preferences', to: '/dashboard/notification-settings', icon: Bell },
  { label: 'Personalization', to: '/dashboard/personalization', icon: SlidersHorizontal },
  { label: 'Settings', to: '/dashboard/settings', icon: Settings },
];

export default function Sidebar({ isOpen, onClose }) {
  const navigate = useNavigate();
  const { logout, isAdmin } = useAuth();
  const items = isAdmin
    ? [...SIDEBAR_ITEMS, { label: 'Admin Console', to: '/admin', icon: Shield }]
    : SIDEBAR_ITEMS;

  const handleLogout = async () => {
    await logout();
    onClose();
    navigate('/login');
  };

  return (
    <>
      <div
        className={`sidebar-backdrop ${isOpen ? 'sidebar-backdrop--open' : ''}`}
        onClick={onClose}
        aria-hidden="true"
      />

      <aside
        className={`sidebar ${isOpen ? 'sidebar--open' : ''}`}
        aria-label="Dashboard Navigation"
      >
        <div className="sidebar__top">
          <Link to="/" className="navbar__brand" aria-label="CricketHub Home">
            <span className="navbar__logo-mark" aria-hidden="true">
              <Trophy size={20} strokeWidth={2.4} />
            </span>
            <span>
              Cricket<span className="navbar__brand-accent">Hub</span>
            </span>
          </Link>

          <button
            type="button"
            className="sidebar__close"
            onClick={onClose}
            aria-label="Close dashboard menu"
          >
            <X size={18} />
          </button>
        </div>

        <span className="sidebar__demo-pill">CricketHub Portal</span>

        <nav className="sidebar__nav">
          {items.map(({ label, to, icon: Icon, end }) => (
            <NavLink
              key={to}
              to={to}
              end={end}
              onClick={onClose}
              className={({ isActive }) =>
                `sidebar__link ${isActive ? 'sidebar__link--active' : ''}`
              }
            >
              <Icon size={18} className="sidebar__link-icon" aria-hidden="true" />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="sidebar__footer">
          <button type="button" className="sidebar__logout" onClick={handleLogout}>
            <LogOut size={18} aria-hidden="true" />
            <span>Logout</span>
          </button>
        </div>
      </aside>
    </>
  );
}
