import { useState } from 'react';
import { Link } from 'react-router-dom';
import { CalendarPlus, Menu, Pencil, Search, Settings, Trophy } from 'lucide-react';
import { getInitials } from '../../utils/cricketConstants';
import { resolveUploadUrl } from '../../services/api/userProfileApi';
import NotificationBell from '../NotificationBell';
import '../../styles/dashboard.css';
import '../../styles/notifications.css';

export default function DashboardHeader({ title, subtitle, profile, onOpenSidebar }) {
  const [avatarBroken, setAvatarBroken] = useState(false);
  const displayName = profile?.fullName?.trim() || 'CricketHub Player';
  const avatarSrc = !avatarBroken
    ? resolveUploadUrl(profile?.profilePictureUrl || profile?.avatarUrl)
    : '';

  return (
    <header className="dash-header">
      <div className="dash-header__left">
        <button
          type="button"
          className="dash-header__menu-btn"
          onClick={onOpenSidebar}
          aria-label="Open dashboard menu"
        >
          <Menu size={20} />
        </button>

        <Link to="/" className="dash-header__brand" aria-label="CricketHub Home">
          <span className="dash-header__brand-mark" aria-hidden="true">
            <Trophy size={16} strokeWidth={2.4} />
          </span>
        </Link>

        <div className="dash-header__titles">
          <h1 className="dash-header__title">{title}</h1>
          {subtitle && <p className="dash-header__subtitle">{subtitle}</p>}
        </div>
      </div>

      <div className="dash-header__right">
        <Link to="/matches/create" className="btn btn-primary btn-sm">
          <CalendarPlus size={15} />
          <span>Create Match</span>
        </Link>

        <Link
          to="/search"
          className="nav-icon-btn dash-header__search-btn"
          aria-label="Global Search"
          title="Global Search"
        >
          <Search size={18} />
        </Link>

        <NotificationBell />

        <Link
          to="/dashboard/settings"
          className="nav-icon-btn dash-header__settings-btn"
          aria-label="Settings"
          title="Settings"
        >
          <Settings size={18} />
        </Link>

        <Link to="/dashboard/profile/edit" className="btn btn-secondary">
          <Pencil size={15} />
          <span>Edit Profile</span>
        </Link>

        <Link
          to="/dashboard/profile"
          className="dash-header__profile-pill"
          title="View My Profile"
          aria-label="My Profile"
        >
          <span className="dash-header__avatar">
            {avatarSrc ? (
              <img src={avatarSrc} alt={displayName} onError={() => setAvatarBroken(true)} />
            ) : (
              getInitials(displayName)
            )}
          </span>
          <span className="dash-header__name">{displayName}</span>
        </Link>
      </div>
    </header>
  );
}
