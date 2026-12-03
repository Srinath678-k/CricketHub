import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, Bell, CheckCircle2, Save, Trash2, Users } from 'lucide-react';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import {
  fetchFollowingApi,
  fetchNotificationPreferencesApi,
  unfollowPlayerApi,
  unfollowTeamApi,
  updateNotificationPreferencesApi,
} from '../../services/api/notificationsApi';
import '../../styles/dashboard.css';
import '../../styles/notifications.css';

const PREFERENCE_ITEMS = [
  {
    key: 'matchReminders',
    label: 'Match Reminders',
    description: 'Receive scheduled reminders before upcoming matches begin.',
  },
  {
    key: 'liveScoreUpdates',
    label: 'Live Match Alerts',
    description: 'Get notified when matches start, innings complete, and results are finalized.',
  },
  {
    key: 'wicketAlerts',
    label: 'Wicket Alerts',
    description: 'Instant real-time alerts whenever a wicket falls.',
  },
  {
    key: 'boundaryAlerts',
    label: 'Boundary Alerts',
    description: 'Real-time alerts for fours and sixes.',
  },
  {
    key: 'playerMilestones',
    label: 'Player Milestones',
    description: 'Celebrate fifties and centuries as they happen.',
  },
  {
    key: 'favoriteTeamAlerts',
    label: 'Favorite Team Alerts',
    description: 'Dedicated updates for teams you follow.',
  },
  {
    key: 'favoritePlayerAlerts',
    label: 'Favorite Player Alerts',
    description: 'Dedicated updates when followed players score milestones or take wickets.',
  },
  {
    key: 'tournamentUpdates',
    label: 'Tournament Notifications',
    description: 'Announcements and schedule updates for tournaments.',
  },
];

export default function NotificationSettings() {
  const [prefs, setPrefs] = useState(null);
  const [following, setFollowing] = useState({ teams: [], players: [] });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [statusMessage, setStatusMessage] = useState('');

  useEffect(() => {
    let active = true;
    setLoading(true);
    Promise.all([
      fetchNotificationPreferencesApi(),
      fetchFollowingApi(),
    ])
      .then(([prefData, followData]) => {
        if (!active) return;
        setPrefs(prefData);
        setFollowing(followData || { teams: [], players: [] });
      })
      .catch((err) => {
        if (active) setError(err.normalizedMessage || 'Unable to load notification preferences.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleToggle = (key) => {
    setPrefs((prev) => ({ ...prev, [key]: !prev[key] }));
    setStatusMessage('');
  };

  const handleSave = async (e) => {
    e.preventDefault();
    if (!prefs) return;
    setSaving(true);
    setError('');
    setStatusMessage('');
    try {
      const updated = await updateNotificationPreferencesApi(prefs);
      setPrefs(updated);
      setStatusMessage('Notification preferences saved to your account.');
    } catch (err) {
      setError(err.normalizedMessage || 'Failed to save preferences.');
    } finally {
      setSaving(false);
    }
  };

  const handleUnfollowTeam = async (teamId) => {
    try {
      const updated = await unfollowTeamApi(teamId);
      setFollowing(updated);
    } catch (err) {
      setError(err.normalizedMessage || 'Failed to unfollow team.');
    }
  };

  const handleUnfollowPlayer = async (playerId) => {
    try {
      const updated = await unfollowPlayerApi(playerId);
      setFollowing(updated);
    } catch (err) {
      setError(err.normalizedMessage || 'Failed to unfollow player.');
    }
  };

  if (loading) {
    return <LoadingSkeleton count={3} />;
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
      <div className="dash-panel">
        <div className="dash-panel__header">
          <div>
            <h1 className="dash-panel__title" style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <Bell size={20} /> Notification Preferences
            </h1>
            <p className="team-card__summary">
              Customize which real-time alerts and scheduled match reminders are delivered to you.
            </p>
          </div>
          <Link to="/notifications" className="btn btn-secondary">
            View Notifications
          </Link>
        </div>

        {error && (
          <div className="auth-alert auth-alert--error" role="alert">
            <AlertCircle size={18} className="auth-alert__icon" />
            <span>{error}</span>
          </div>
        )}

        {statusMessage && (
          <div className="auth-alert auth-alert--success" role="status">
            <CheckCircle2 size={18} className="auth-alert__icon" />
            <span>{statusMessage}</span>
          </div>
        )}

        {prefs && (
          <form onSubmit={handleSave} style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
            <div className="toggle-list">
              {PREFERENCE_ITEMS.map((item) => (
                <div key={item.key} className="toggle-row">
                  <div className="toggle-row__info">
                    <span className="toggle-row__title">{item.label}</span>
                    <span className="toggle-row__desc">{item.description}</span>
                  </div>
                  <label className="toggle-switch">
                    <input
                      type="checkbox"
                      checked={Boolean(prefs[item.key])}
                      onChange={() => handleToggle(item.key)}
                      aria-label={item.label}
                    />
                    <span className="toggle-switch__slider" />
                  </label>
                </div>
              ))}
            </div>

            <div className="form-field" style={{ maxWidth: '300px' }}>
              <label htmlFor="reminder-minutes" className="form-field__label">
                Reminder Lead Time
              </label>
              <select
                id="reminder-minutes"
                className="form-field__select"
                value={prefs.reminderMinutesBefore ?? 30}
                onChange={(e) =>
                  setPrefs((prev) => ({
                    ...prev,
                    reminderMinutesBefore: Number(e.target.value),
                  }))
                }
              >
                <option value={15}>15 minutes before match</option>
                <option value={30}>30 minutes before match</option>
                <option value={60}>1 hour before match</option>
                <option value={120}>2 hours before match</option>
              </select>
            </div>

            <div>
              <button type="submit" className="btn btn-primary" disabled={saving}>
                <Save size={16} /> {saving ? 'Saving...' : 'Save Preferences'}
              </button>
            </div>
          </form>
        )}
      </div>

      {/* Followed Teams & Players */}
      <div className="dash-panel">
        <div className="dash-panel__header">
          <h2 className="dash-panel__title" style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <Users size={18} /> Followed Teams &amp; Players
          </h2>
          <div style={{ display: 'flex', gap: '0.5rem' }}>
            <Link to="/teams" className="btn btn-sm btn-secondary">Browse Teams</Link>
            <Link to="/players" className="btn btn-sm btn-secondary">Browse Players</Link>
          </div>
        </div>

        <div className="form-grid-2">
          <div>
            <h3 className="form-field__label" style={{ marginBottom: '0.5rem' }}>
              Favorite Teams ({following.teams?.length || 0})
            </h3>
            {!following.teams || following.teams.length === 0 ? (
              <p className="team-card__summary">No followed teams yet.</p>
            ) : (
              <div className="request-list">
                {following.teams.map((t) => (
                  <div key={t.id} className="request-row">
                    <div className="request-row__info">
                      <Link to={`/teams/${t.id}`} className="request-row__title">
                        {t.name} ({t.shortName})
                      </Link>
                      <span className="request-row__meta">{t.city}</span>
                    </div>
                    <button
                      type="button"
                      className="btn btn-ghost"
                      onClick={() => handleUnfollowTeam(t.id)}
                      aria-label={`Unfollow ${t.name}`}
                    >
                      <Trash2 size={15} />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div>
            <h3 className="form-field__label" style={{ marginBottom: '0.5rem' }}>
              Favorite Players ({following.players?.length || 0})
            </h3>
            {!following.players || following.players.length === 0 ? (
              <p className="team-card__summary">No followed players yet.</p>
            ) : (
              <div className="request-list">
                {following.players.map((p) => (
                  <div key={p.id} className="request-row">
                    <div className="request-row__info">
                      <Link to={`/players/${p.id}`} className="request-row__title">
                        {p.fullName}
                      </Link>
                      <span className="request-row__meta">
                        {p.playingRole} &bull; {p.nationality}
                      </span>
                    </div>
                    <button
                      type="button"
                      className="btn btn-ghost"
                      onClick={() => handleUnfollowPlayer(p.id)}
                      aria-label={`Unfollow ${p.fullName}`}
                    >
                      <Trash2 size={15} />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
