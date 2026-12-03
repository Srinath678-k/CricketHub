import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, Bell, CheckCircle2, Save, SlidersHorizontal } from 'lucide-react';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { fetchTournaments } from '../../services/api/tournamentsApi';
import {
  fetchUserPreferencesApi,
  updateUserPreferencesApi,
} from '../../services/api/userProfileApi';
import { applyTheme } from '../../utils/theme';
import '../../styles/dashboard.css';

export default function PersonalizationSettings() {
  const [prefs, setPrefs] = useState(null);
  const [tournaments, setTournaments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [statusMessage, setStatusMessage] = useState('');

  useEffect(() => {
    let active = true;
    setLoading(true);
    Promise.all([
      fetchUserPreferencesApi(),
      fetchTournaments({ size: 50 }).catch(() => ({ items: [] })),
    ])
      .then(([prefData, tourData]) => {
        if (!active) return;
        setPrefs(prefData);
        setTournaments(tourData?.items || []);
      })
      .catch((err) => {
        if (active) setError(err.normalizedMessage || 'Unable to load personalization preferences.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleSave = async (e) => {
    e.preventDefault();
    if (!prefs) return;
    setSaving(true);
    setError('');
    setStatusMessage('');
    try {
      const updated = await updateUserPreferencesApi(prefs);
      setPrefs(updated);
      if (updated?.theme) {
        applyTheme(updated.theme.toLowerCase());
      }
      setStatusMessage('Personalization preferences saved to MySQL.');
    } catch (err) {
      setError(err.normalizedMessage || 'Failed to save preferences.');
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return <LoadingSkeleton count={3} />;
  }

  return (
    <div className="dash-panel">
      <div className="dash-panel__header">
        <div>
          <h1 className="dash-panel__title" style={{ display: 'flex', alignItems: 'center', gap: '0.45rem' }}>
            <SlidersHorizontal size={20} /> Personalization Settings
          </h1>
          <p className="team-card__summary">
            Customize your default cricket format, favorite tournament, country, dashboard layout, and theme.
          </p>
        </div>
        <Link to="/dashboard/notification-settings" className="btn btn-secondary">
          <Bell size={15} /> Notification Preferences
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
          <div className="form-grid-2">
            <div className="form-field">
              <label htmlFor="pref-format" className="form-field__label">
                Preferred Cricket Format
              </label>
              <select
                id="pref-format"
                className="form-field__select"
                value={prefs.preferredFormat || 'T20'}
                onChange={(e) => setPrefs((p) => ({ ...p, preferredFormat: e.target.value }))}
              >
                <option value="T20">T20</option>
                <option value="ODI">ODI</option>
                <option value="Test">Test</option>
              </select>
            </div>

            <div className="form-field">
              <label htmlFor="pref-tournament" className="form-field__label">
                Favorite Tournament
              </label>
              <select
                id="pref-tournament"
                className="form-field__select"
                value={prefs.favoriteTournamentId || ''}
                onChange={(e) =>
                  setPrefs((p) => ({
                    ...p,
                    favoriteTournamentId: e.target.value ? Number(e.target.value) : null,
                  }))
                }
              >
                <option value="">None selected</option>
                {tournaments.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.name} ({t.format})
                  </option>
                ))}
              </select>
            </div>

            <div className="form-field">
              <label htmlFor="pref-country" className="form-field__label">
                Preferred Country
              </label>
              <input
                id="pref-country"
                type="text"
                className="form-field__input"
                placeholder="e.g., India, Australia, England"
                value={prefs.preferredCountry || ''}
                onChange={(e) => setPrefs((p) => ({ ...p, preferredCountry: e.target.value }))}
              />
            </div>

            <div className="form-field">
              <label htmlFor="pref-layout" className="form-field__label">
                Dashboard Layout
              </label>
              <select
                id="pref-layout"
                className="form-field__select"
                value={prefs.dashboardLayout || 'STANDARD'}
                onChange={(e) => setPrefs((p) => ({ ...p, dashboardLayout: e.target.value }))}
              >
                <option value="STANDARD">Standard Cards</option>
                <option value="COMPACT">Compact Feed</option>
              </select>
            </div>

            <div className="form-field">
              <label htmlFor="pref-theme" className="form-field__label">
                Theme Preference
              </label>
              <select
                id="pref-theme"
                className="form-field__select"
                value={prefs.theme || 'DARK'}
                onChange={(e) => setPrefs((p) => ({ ...p, theme: e.target.value }))}
              >
                <option value="DARK">Dark Stadium</option>
                <option value="LIGHT">Light Mode</option>
              </select>
            </div>
          </div>

          <div>
            <button type="submit" className="btn btn-primary" disabled={saving}>
              <Save size={16} /> {saving ? 'Saving...' : 'Save Personalization'}
            </button>
          </div>
        </form>
      )}
    </div>
  );
}
