import { useEffect, useState } from 'react';
import { Link, NavLink, useLocation, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Calendar,
  CalendarPlus,
  Home,
  LayoutDashboard,
  LogOut,
  Plus,
  Settings,
  Shield,
  Trophy,
  User,
  Users,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { getInitials } from '../utils/cricketConstants';
import '../styles/responsive.css';

export default function MobileBottomNav() {
  const { isAuthenticated, isAdmin, isOrganizer, user, logout } = useAuth();
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const [activeSheet, setActiveSheet] = useState(null); // null | 'create' | 'profile'

  useEffect(() => {
    setActiveSheet(null);
  }, [pathname]);

  useEffect(() => {
    if (!activeSheet) return undefined;
    const onKeyDown = (event) => {
      if (event.key === 'Escape') setActiveSheet(null);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [activeSheet]);

  useEffect(() => {
    const handleOpenProfile = () => {
      if (!isAuthenticated) {
        navigate('/login');
        return;
      }
      setActiveSheet((prev) => (prev === 'profile' ? null : 'profile'));
    };
    window.addEventListener('crickethub:open-profile-sheet', handleOpenProfile);
    return () => window.removeEventListener('crickethub:open-profile-sheet', handleOpenProfile);
  }, [isAuthenticated, navigate]);

  const handleCreateClick = () => {
    if (!isAuthenticated) {
      navigate('/login', { state: { from: { pathname: '/matches/create' } } });
      return;
    }
    setActiveSheet((prev) => (prev === 'create' ? null : 'create'));
  };

  const handleProfileClick = () => {
    if (!isAuthenticated) {
      navigate('/login');
      return;
    }
    setActiveSheet((prev) => (prev === 'profile' ? null : 'profile'));
  };

  const handleLogout = async () => {
    setActiveSheet(null);
    await logout();
    navigate('/login');
  };

  const displayName = user?.fullName?.trim() || 'CricketHub Player';
  const profileActive =
    activeSheet === 'profile' ||
    pathname.startsWith('/dashboard');

  return (
    <>
      {activeSheet && (
        <div
          className="mobile-sheet-backdrop"
          onClick={() => setActiveSheet(null)}
          aria-hidden="true"
        />
      )}

      {activeSheet === 'create' && (
        <div
          id="mobile-create-sheet"
          className="mobile-sheet"
          role="dialog"
          aria-modal="true"
          aria-label="Create Action Menu"
        >
          <div className="mobile-sheet__header">
            <h2 className="mobile-sheet__title">Quick Create</h2>
            <button
              type="button"
              className="mobile-sheet__close"
              onClick={() => setActiveSheet(null)}
              aria-label="Close create menu"
            >
              <X size={18} />
            </button>
          </div>

          <div className="mobile-sheet__list">
            <Link
              to="/matches/create"
              className="mobile-sheet__item mobile-sheet__item--primary"
              onClick={() => setActiveSheet(null)}
            >
              <CalendarPlus size={19} aria-hidden="true" />
              <div>
                <strong>Create Match</strong>
                <span>Schedule a new fixture &amp; start live scoring</span>
              </div>
            </Link>

            <Link
              to="/teams/create"
              className="mobile-sheet__item"
              onClick={() => setActiveSheet(null)}
            >
              <Users size={19} aria-hidden="true" />
              <div>
                <strong>Create Team</strong>
                <span>Register a club and become squad captain</span>
              </div>
            </Link>

            {(isOrganizer || isAdmin) && (
              <Link
                to="/tournaments/create"
                className="mobile-sheet__item"
                onClick={() => setActiveSheet(null)}
              >
                <Trophy size={19} aria-hidden="true" />
                <div>
                  <strong>Create Tournament</strong>
                  <span>Launch a league or knockout competition</span>
                </div>
              </Link>
            )}
          </div>
        </div>
      )}

      {activeSheet === 'profile' && (
        <div
          id="mobile-profile-sheet"
          className="mobile-sheet"
          role="dialog"
          aria-modal="true"
          aria-label="Account Menu"
        >
          <div className="mobile-sheet__header">
            <div className="mobile-sheet__user">
              <span className="dash-header__avatar" aria-hidden="true">
                {getInitials(displayName)}
              </span>
              <div style={{ minWidth: 0 }}>
                <strong className="mobile-sheet__title" style={{ display: 'block' }}>
                  {displayName}
                </strong>
                <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>
                  {user?.accountRole || 'PLAYER'}
                </span>
              </div>
            </div>
            <button
              type="button"
              className="mobile-sheet__close"
              onClick={() => setActiveSheet(null)}
              aria-label="Close account menu"
            >
              <X size={18} />
            </button>
          </div>

          <div className="mobile-sheet__list">
            <Link
              to="/dashboard"
              className="mobile-sheet__item"
              onClick={() => setActiveSheet(null)}
            >
              <LayoutDashboard size={18} aria-hidden="true" />
              <div>
                <strong>Dashboard</strong>
                <span>Overview, feed &amp; upcoming fixtures</span>
              </div>
            </Link>

            <Link
              to="/dashboard/profile"
              className="mobile-sheet__item"
              onClick={() => setActiveSheet(null)}
            >
              <User size={18} aria-hidden="true" />
              <div>
                <strong>Account Information</strong>
                <span>View &amp; edit profile, cover &amp; avatar</span>
              </div>
            </Link>

            <Link
              to="/dashboard/statistics"
              className="mobile-sheet__item"
              onClick={() => setActiveSheet(null)}
            >
              <BarChart3 size={18} aria-hidden="true" />
              <div>
                <strong>Personal Statistics</strong>
                <span>Batting, bowling &amp; match analytics</span>
              </div>
            </Link>

            <Link
              to="/dashboard/settings"
              className="mobile-sheet__item"
              onClick={() => setActiveSheet(null)}
            >
              <Settings size={18} aria-hidden="true" />
              <div>
                <strong>Settings</strong>
                <span>Preferences &amp; alert settings</span>
              </div>
            </Link>

            {isAdmin && (
              <Link
                to="/admin"
                className="mobile-sheet__item"
                onClick={() => setActiveSheet(null)}
              >
                <Shield size={18} aria-hidden="true" />
                <div>
                  <strong>Admin Console</strong>
                  <span>Manage users, teams &amp; tournaments</span>
                </div>
              </Link>
            )}

            <button
              type="button"
              className="mobile-sheet__item mobile-sheet__item--danger"
              onClick={handleLogout}
            >
              <LogOut size={18} aria-hidden="true" />
              <div>
                <strong>Logout</strong>
                <span>Sign out of CricketHub</span>
              </div>
            </button>
          </div>
        </div>
      )}

      <nav className="mobile-bottom-nav" aria-label="Mobile Bottom Navigation">
        <NavLink
          to="/"
          end
          className={({ isActive }) =>
            `mobile-bottom-nav__item ${isActive ? 'mobile-bottom-nav__item--active' : ''}`
          }
        >
          <Home size={20} strokeWidth={2.1} aria-hidden="true" />
          <span className="mobile-bottom-nav__label">Home</span>
        </NavLink>

        <NavLink
          to="/matches"
          className={({ isActive }) =>
            `mobile-bottom-nav__item ${isActive ? 'mobile-bottom-nav__item--active' : ''}`
          }
        >
          <Calendar size={20} strokeWidth={2.1} aria-hidden="true" />
          <span className="mobile-bottom-nav__label">Matches</span>
        </NavLink>

        <button
          type="button"
          className={`mobile-bottom-nav__item mobile-bottom-nav__create ${
            activeSheet === 'create' ? 'mobile-bottom-nav__create--active' : ''
          }`}
          aria-expanded={activeSheet === 'create'}
          aria-controls="mobile-create-sheet"
          onClick={handleCreateClick}
        >
          <span className="mobile-bottom-nav__create-pill" aria-hidden="true">
            <Plus size={20} strokeWidth={2.6} />
          </span>
          <span className="mobile-bottom-nav__label">Create</span>
        </button>

        <NavLink
          to="/teams"
          className={({ isActive }) =>
            `mobile-bottom-nav__item ${isActive ? 'mobile-bottom-nav__item--active' : ''}`
          }
        >
          <Users size={20} strokeWidth={2.1} aria-hidden="true" />
          <span className="mobile-bottom-nav__label">Teams</span>
        </NavLink>

        <button
          type="button"
          className={`mobile-bottom-nav__item ${profileActive ? 'mobile-bottom-nav__item--active' : ''}`}
          aria-expanded={activeSheet === 'profile'}
          aria-controls="mobile-profile-sheet"
          onClick={handleProfileClick}
        >
          <User size={20} strokeWidth={2.1} aria-hidden="true" />
          <span className="mobile-bottom-nav__label">Profile</span>
        </button>
      </nav>
    </>
  );
}
