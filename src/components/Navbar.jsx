import { useEffect, useRef, useState } from 'react';
import { Link, NavLink, useLocation, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  Bell,
  CalendarPlus,
  ChevronDown,
  LayoutDashboard,
  LogOut,
  Menu,
  Search,
  Trophy,
  User,
  Users,
  X,
} from 'lucide-react';
import { useScrolled } from '../hooks/useScrolled';
import { useAuth } from '../context/AuthContext';
import { fetchMyLiveMatches } from '../services/api/matchesApi';
import NotificationBell from './NotificationBell';
import DemoLoginButton from './DemoLoginButton';
import UserAvatar from './UserAvatar';
import '../styles/navbar.css';
import '../styles/notifications.css';

const NAV_LINKS = [
  { label: 'Home', to: '/', end: true },
  { label: 'Matches', to: '/matches' },
  { label: 'Players', to: '/players' },
  { label: 'Teams', to: '/teams' },
  { label: 'Tournaments', to: '/tournaments' },
];

const SECONDARY_LINKS = [
  { label: 'Rankings', to: '/rankings' },
  { label: 'Compare Players', to: '/compare' },
  { label: 'Search', to: '/search' },
];

export default function Navbar() {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [profileMenuOpen, setProfileMenuOpen] = useState(false);
  const [myLiveMatch, setMyLiveMatch] = useState(null);
  const profileRef = useRef(null);
  const isScrolled = useScrolled(16);
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const { isAuthenticated, user, logout } = useAuth();

  const displayName = user?.fullName?.trim() || user?.username || 'Account';

  useEffect(() => {
    setMobileMenuOpen(false);
    setProfileMenuOpen(false);
  }, [pathname]);

  useEffect(() => {
    if (!isAuthenticated) {
      setMyLiveMatch(null);
      return;
    }
    let active = true;
    fetchMyLiveMatches()
      .then((list) => {
        if (active) setMyLiveMatch(Array.isArray(list) && list.length > 0 ? list[0] : null);
      })
      .catch(() => {
        if (active) setMyLiveMatch(null);
      });
    return () => {
      active = false;
    };
  }, [isAuthenticated, pathname]);

  useEffect(() => {
    if (!profileMenuOpen) return undefined;
    const handleOutside = (e) => {
      if (profileRef.current && !profileRef.current.contains(e.target)) {
        setProfileMenuOpen(false);
      }
    };
    const handleEsc = (e) => {
      if (e.key === 'Escape') setProfileMenuOpen(false);
    };
    document.addEventListener('mousedown', handleOutside);
    window.addEventListener('keydown', handleEsc);
    return () => {
      document.removeEventListener('mousedown', handleOutside);
      window.removeEventListener('keydown', handleEsc);
    };
  }, [profileMenuOpen]);

  const toggleMenu = () => setMobileMenuOpen((prev) => !prev);

  const handleLogout = async () => {
    setProfileMenuOpen(false);
    setMobileMenuOpen(false);
    await logout();
    navigate('/login');
  };

  const handleMobileAvatarClick = () => {
    window.dispatchEvent(new CustomEvent('crickethub:open-profile-sheet'));
  };

  return (
    <header className={`navbar ${isScrolled ? 'navbar--scrolled' : ''}`}>
      <div className="container navbar__inner">
        <Link to="/" className="navbar__brand" aria-label="CricketHub Home">
          <span className="navbar__logo-mark" aria-hidden="true">
            <Trophy size={20} strokeWidth={2.4} />
          </span>
          <span>
            Cricket<span className="navbar__brand-accent">Hub</span>
          </span>
        </Link>

        <nav className="navbar__links" aria-label="Primary Navigation">
          {NAV_LINKS.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              className={({ isActive }) =>
                `navbar__link ${isActive ? 'navbar__link--active' : ''}`
              }
            >
              {item.label}
            </NavLink>
          ))}
        </nav>

        <div className="navbar__actions">
          {isAuthenticated && (
            <Link to="/matches/create" className="btn btn-primary btn-sm">
              <CalendarPlus size={15} /> Create Match
            </Link>
          )}

          <Link
            to="/search"
            className="nav-icon-btn"
            aria-label="Global Search"
            title="Global Search"
          >
            <Search size={18} />
          </Link>

          {isAuthenticated ? (
            <>
              {myLiveMatch && (
                <Link
                  to={`/matches/${myLiveMatch.matchId}/score`}
                  className="btn btn-sm btn-primary"
                  style={{ whiteSpace: 'nowrap' }}
                  title={`Resume scoring ${myLiveMatch.team1ShortCode || myLiveMatch.team1Name} vs ${myLiveMatch.team2ShortCode || myLiveMatch.team2Name}`}
                >
                  ● Live – Continue
                </Link>
              )}
              <NotificationBell />

              <div className="navbar__profile-wrap" ref={profileRef}>
                <button
                  type="button"
                  className="navbar__profile-btn"
                  onClick={() => setProfileMenuOpen((prev) => !prev)}
                  aria-expanded={profileMenuOpen}
                  aria-haspopup="menu"
                  aria-label="User account menu"
                >
                  <UserAvatar user={user} className="navbar__profile-avatar" />
                  <span className="navbar__profile-name">{displayName}</span>
                  <ChevronDown size={15} aria-hidden="true" />
                </button>

                {profileMenuOpen && (
                  <div className="navbar__profile-menu" role="menu" aria-label="Profile Menu">
                    <div className="navbar__profile-menu-header">
                      <strong>{displayName}</strong>
                      <span>{user?.accountRole || 'PLAYER'}</span>
                    </div>
                    <Link to="/dashboard/profile" className="navbar__profile-item" role="menuitem">
                      <User size={15} /> My Profile
                    </Link>
                    <Link to="/dashboard" className="navbar__profile-item" role="menuitem">
                      <LayoutDashboard size={15} /> Dashboard
                    </Link>
                    <Link to="/dashboard/statistics" className="navbar__profile-item" role="menuitem">
                      <BarChart3 size={15} /> My Statistics
                    </Link>
                    <Link to="/dashboard/teams" className="navbar__profile-item" role="menuitem">
                      <Users size={15} /> My Teams
                    </Link>
                    <Link to="/notifications" className="navbar__profile-item" role="menuitem">
                      <Bell size={15} /> Notifications
                    </Link>
                    <button
                      type="button"
                      onClick={handleLogout}
                      className="navbar__profile-item navbar__profile-item--danger"
                      role="menuitem"
                    >
                      <LogOut size={15} /> Logout
                    </button>
                  </div>
                )}
              </div>
            </>
          ) : (
            <>
              <DemoLoginButton variant="small" label="Try Demo" />
              <Link to="/login" className="btn btn-ghost">
                Login
              </Link>
              <Link to="/register" className="btn btn-primary">
                Register
              </Link>
            </>
          )}
        </div>

        <div className="navbar__mobile-utility">
          {isAuthenticated && myLiveMatch && (
            <Link
              to={`/matches/${myLiveMatch.matchId}/score`}
              className="btn btn-sm btn-primary"
              style={{ fontSize: '0.75rem', padding: '0.3rem 0.55rem', whiteSpace: 'nowrap' }}
            >
              ● Live
            </Link>
          )}
          <Link
            to="/search"
            className="nav-icon-btn"
            aria-label="Global Search"
            title="Global Search"
          >
            <Search size={18} />
          </Link>

          {isAuthenticated && <NotificationBell />}

          {isAuthenticated ? (
            <button
              type="button"
              className="navbar__profile-avatar"
              onClick={handleMobileAvatarClick}
              aria-label="Open account menu"
              title={displayName}
              style={{ border: '1px solid var(--border-subtle)', cursor: 'pointer', padding: 0 }}
            >
              <UserAvatar user={user} className="navbar__profile-avatar" style={{ border: 'none' }} />
            </button>
          ) : (
            <Link to="/login" className="btn btn-primary btn-sm">
              Login
            </Link>
          )}

          <button
            type="button"
            className="navbar__toggle"
            onClick={toggleMenu}
            aria-expanded={mobileMenuOpen}
            aria-controls="mobile-nav-drawer"
            aria-label={mobileMenuOpen ? 'Close navigation menu' : 'Open navigation menu'}
          >
            {mobileMenuOpen ? <X size={22} /> : <Menu size={22} />}
          </button>
        </div>
      </div>

      <div
        id="mobile-nav-drawer"
        className={`navbar__mobile-menu ${mobileMenuOpen ? 'navbar__mobile-menu--open' : ''}`}
      >
        <nav className="navbar__mobile-links" aria-label="Mobile Navigation">
          {NAV_LINKS.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              className={({ isActive }) =>
                `navbar__mobile-link ${isActive ? 'navbar__mobile-link--active' : ''}`
              }
            >
              {item.label}
            </NavLink>
          ))}
          {SECONDARY_LINKS.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) =>
                `navbar__mobile-link ${isActive ? 'navbar__mobile-link--active' : ''}`
              }
            >
              {item.label}
            </NavLink>
          ))}
          {isAuthenticated && (
            <>
              <NavLink
                to="/matches/create"
                className={({ isActive }) =>
                  `navbar__mobile-link ${isActive ? 'navbar__mobile-link--active' : ''}`
                }
              >
                Create Match
              </NavLink>
              <NavLink
                to="/notifications"
                className={({ isActive }) =>
                  `navbar__mobile-link ${isActive ? 'navbar__mobile-link--active' : ''}`
                }
              >
                Notifications
              </NavLink>
            </>
          )}
        </nav>

        <div className="navbar__mobile-actions">
          {isAuthenticated ? (
            <button
              type="button"
              onClick={handleLogout}
              className="btn btn-secondary"
              style={{ gridColumn: 'span 2' }}
            >
              <LogOut size={16} /> Logout ({displayName})
            </button>
          ) : (
            <>
              <DemoLoginButton
                variant="outline"
                label="Try Demo"
                style={{ gridColumn: 'span 2' }}
                onSuccess={() => setMobileMenuOpen(false)}
              />
              <Link to="/login" className="btn btn-secondary">
                Login
              </Link>
              <Link to="/register" className="btn btn-primary">
                Register
              </Link>
            </>
          )}
        </div>
      </div>
    </header>
  );
}
