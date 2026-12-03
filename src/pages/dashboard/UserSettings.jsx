import { Link } from 'react-router-dom';
import { Bell, Moon, ShieldCheck, SlidersHorizontal, Sun, User } from 'lucide-react';
import { applyTheme, getStoredTheme } from '../../utils/theme';
import { useState } from 'react';
import '../../styles/dashboard.css';
import '../../styles/profile.css';

export default function UserSettings() {
  const [theme, setTheme] = useState(() => getStoredTheme());

  const handleTheme = (next) => {
    setTheme(next);
    applyTheme(next);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
      <section className="dash-panel">
        <div className="dash-panel__header">
          <h2 className="dash-panel__title">Appearance</h2>
        </div>
        <div style={{ display: 'flex', gap: '0.75rem', flexWrap: 'wrap' }}>
          <button
            type="button"
            className={`btn ${theme === 'dark' ? 'btn-primary' : 'btn-secondary'}`}
            onClick={() => handleTheme('dark')}
          >
            <Moon size={16} /> Dark Stadium
          </button>
          <button
            type="button"
            className={`btn ${theme === 'light' ? 'btn-primary' : 'btn-secondary'}`}
            onClick={() => handleTheme('light')}
          >
            <Sun size={16} /> Light Mode
          </button>
        </div>
      </section>

      <section className="dash-panel">
        <div className="dash-panel__header">
          <h2 className="dash-panel__title">Account &amp; Preferences</h2>
        </div>
        <div className="request-list">
          <div className="request-row">
            <div className="request-row__info">
              <span className="request-row__title">Profile, Avatar &amp; Cover</span>
              <span className="request-row__meta">Update your full name, username, country, bio, avatar, or cover image.</span>
            </div>
            <Link to="/dashboard/profile/edit" className="btn btn-sm btn-secondary">
              <User size={14} /> Edit Profile
            </Link>
          </div>
          <div className="request-row">
            <div className="request-row__info">
              <span className="request-row__title">Notification Preferences</span>
              <span className="request-row__meta">Configure match reminders, wicket alerts, and favorite updates.</span>
            </div>
            <Link to="/dashboard/notification-settings" className="btn btn-sm btn-secondary">
              <Bell size={14} /> Alert Settings
            </Link>
          </div>
          <div className="request-row">
            <div className="request-row__info">
              <span className="request-row__title">Personalization</span>
              <span className="request-row__meta">Set preferred cricket format, favorite tournament, and dashboard layout.</span>
            </div>
            <Link to="/dashboard/personalization" className="btn btn-sm btn-secondary">
              <SlidersHorizontal size={14} /> Personalize
            </Link>
          </div>
          <div className="request-row">
            <div className="request-row__info">
              <span className="request-row__title">Security</span>
              <span className="request-row__meta">All account updates and sessions are protected by JWT authentication.</span>
            </div>
            <span className="dash-badge"><ShieldCheck size={14} /> Secured</span>
          </div>
        </div>
      </section>
    </div>
  );
}
