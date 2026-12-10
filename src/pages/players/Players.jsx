import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertCircle,
  ArrowUpRight,
  CheckCircle2,
  Plus,
  RotateCcw,
  Search,
  Trash2,
  User,
  X,
} from 'lucide-react';
import SectionTitle from '../../components/SectionTitle';
import EmptyState from '../../components/EmptyState';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import FormInput from '../../components/FormInput';
import { useAuth } from '../../context/AuthContext';
import { getInitials, PLAYER_ROLES, BATTING_STYLES } from '../../utils/cricketConstants';
import {
  createPlayer,
  deletePlayer,
  fetchPlayers,
  saveMyPlayerProfileApi,
} from '../../services/api/playersApi';
import { resolveUploadUrl } from '../../services/api/userProfileApi';
import '../../styles/home.css';
import '../../styles/teams.css';

export default function Players() {
  const { isAdmin, isAuthenticated } = useAuth();
  const [players, setPlayers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [search, setSearch] = useState('');
  const [roleFilter, setRoleFilter] = useState('');
  const [nationalityFilter, setNationalityFilter] = useState('');

  const [showCreate, setShowCreate] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [feedback, setFeedback] = useState({ type: '', message: '' });
  const [newPlayer, setNewPlayer] = useState({
    fullName: '',
    nationality: '',
    playingRole: 'All-rounder',
    battingStyle: 'Right-hand',
    bowlingStyle: '',
    jerseyNumber: '',
  });

  const loadPlayers = async () => {
    setLoading(true);
    setError('');
    try {
      const paged = await fetchPlayers({
        search: search.trim() || undefined,
        role: roleFilter || undefined,
        nationality: nationalityFilter.trim() || undefined,
        size: 24,
      });
      setPlayers(paged?.items || []);
    } catch (err) {
      setError(err.normalizedMessage || 'Failed to load players.');
      setPlayers([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    const timer = setTimeout(() => {
      loadPlayers();
    }, 250);
    return () => clearTimeout(timer);
  }, [search, roleFilter, nationalityFilter]);

  const handleCreate = async (e) => {
    e.preventDefault();
    if (!newPlayer.fullName.trim()) {
      setFeedback({ type: 'error', message: 'Player full name is required.' });
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        fullName: newPlayer.fullName.trim(),
        nationality: newPlayer.nationality.trim() || null,
        playingRole: newPlayer.playingRole,
        battingStyle: newPlayer.battingStyle,
        bowlingStyle: newPlayer.bowlingStyle.trim() || null,
        jerseyNumber: newPlayer.jerseyNumber ? Number(newPlayer.jerseyNumber) : null,
      };
      if (isAdmin) {
        await createPlayer(payload);
      } else {
        await saveMyPlayerProfileApi(payload);
      }
      setFeedback({ type: 'success', message: isAdmin ? 'Player created successfully.' : 'Your player profile has been saved.' });
      setShowCreate(false);
      setNewPlayer({
        fullName: '',
        nationality: '',
        playingRole: 'All-rounder',
        battingStyle: 'Right-hand',
        bowlingStyle: '',
        jerseyNumber: '',
      });
      loadPlayers();
    } catch (err) {
      setFeedback({ type: 'error', message: err.normalizedMessage || 'Failed to create player.' });
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id, name) => {
    if (!window.confirm(`Delete player "${name}"?`)) return;
    try {
      await deletePlayer(id);
      setFeedback({ type: 'success', message: `Deleted ${name}.` });
      loadPlayers();
    } catch (err) {
      setFeedback({ type: 'error', message: err.normalizedMessage || 'Failed to delete player.' });
    }
  };

  const hasFilters = Boolean(search.trim() || roleFilter || nationalityFilter.trim());

  return (
    <>
      <section className="page-header">
        <div className="container">
          <SectionTitle
            eyebrow="Player Directory"
            title="Cricket Players"
            subtitle="Browse registered players, filter by role or nationality, and inspect player profiles."
            action={
              isAdmin ? (
                <button
                  type="button"
                  className="btn btn-primary btn-lg"
                  onClick={() => setShowCreate((p) => !p)}
                >
                  {showCreate ? <X size={18} /> : <Plus size={18} />}
                  {showCreate ? 'Close Form' : 'Add Player'}
                </button>
              ) : null
            }
          />
        </div>
      </section>

      <section className="section">
        <div className="container">
          {feedback.message && (
            <div
              className={`auth-alert ${
                feedback.type === 'error' ? 'auth-alert--error' : 'auth-alert--success'
              }`}
              role="status"
            >
              {feedback.type === 'error' ? (
                <AlertCircle size={18} className="auth-alert__icon" />
              ) : (
                <CheckCircle2 size={18} className="auth-alert__icon" />
              )}
              <span>{feedback.message}</span>
            </div>
          )}

          {isAdmin && showCreate && (
            <form className="dash-panel" style={{ marginBottom: '1.75rem' }} onSubmit={handleCreate}>
              <h2 className="dash-panel__title">Create New Player (Admin)</h2>
              <div className="form-grid-2">
                <FormInput
                  id="new-player-name"
                  label="Full Name"
                  value={newPlayer.fullName}
                  onChange={(e) => setNewPlayer((p) => ({ ...p, fullName: e.target.value }))}
                  required
                />
                <FormInput
                  id="new-player-nat"
                  label="Nationality"
                  value={newPlayer.nationality}
                  onChange={(e) => setNewPlayer((p) => ({ ...p, nationality: e.target.value }))}
                />
                <div className="form-field">
                  <label htmlFor="new-player-role" className="form-field__label">
                    Playing Role
                  </label>
                  <select
                    id="new-player-role"
                    value={newPlayer.playingRole}
                    onChange={(e) => setNewPlayer((p) => ({ ...p, playingRole: e.target.value }))}
                    className="form-field__select"
                  >
                    {PLAYER_ROLES.map((r) => (
                      <option key={r} value={r}>
                        {r}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="form-field">
                  <label htmlFor="new-player-bat" className="form-field__label">
                    Batting Style
                  </label>
                  <select
                    id="new-player-bat"
                    value={newPlayer.battingStyle}
                    onChange={(e) => setNewPlayer((p) => ({ ...p, battingStyle: e.target.value }))}
                    className="form-field__select"
                  >
                    {BATTING_STYLES.map((s) => (
                      <option key={s} value={s}>
                        {s}
                      </option>
                    ))}
                  </select>
                </div>
                <FormInput
                  id="new-player-bowl"
                  label="Bowling Style"
                  value={newPlayer.bowlingStyle}
                  onChange={(e) => setNewPlayer((p) => ({ ...p, bowlingStyle: e.target.value }))}
                />
                <FormInput
                  id="new-player-jersey"
                  type="number"
                  label="Jersey Number"
                  value={newPlayer.jerseyNumber}
                  onChange={(e) => setNewPlayer((p) => ({ ...p, jerseyNumber: e.target.value }))}
                />
              </div>
              <div className="edit-form-actions">
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  {submitting ? 'Saving...' : 'Create Player'}
                </button>
              </div>
            </form>
          )}

          {/* Filters */}
          <div className="teams-toolbar" role="search">
            <div className="teams-filter-grid teams-filter-grid--4">
              <div className="teams-search-wrap">
                <Search size={17} className="teams-search-icon" aria-hidden="true" />
                <input
                  type="search"
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  placeholder="Search player name..."
                  aria-label="Search player name"
                  className="teams-search-input"
                />
              </div>

              <select
                value={roleFilter}
                onChange={(e) => setRoleFilter(e.target.value)}
                aria-label="Filter by role"
                className="teams-filter-select"
              >
                <option value="">All Roles</option>
                {PLAYER_ROLES.map((r) => (
                  <option key={r} value={r}>
                    {r}
                  </option>
                ))}
              </select>

              <input
                type="text"
                value={nationalityFilter}
                onChange={(e) => setNationalityFilter(e.target.value)}
                placeholder="Nationality..."
                aria-label="Filter by nationality"
                className="teams-filter-select"
              />

              {hasFilters && (
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => {
                    setSearch('');
                    setRoleFilter('');
                    setNationalityFilter('');
                  }}
                >
                  <RotateCcw size={15} /> Clear
                </button>
              )}
            </div>
          </div>

          {error && (
            <div className="auth-alert auth-alert--error" role="alert">
              <AlertCircle size={18} className="auth-alert__icon" />
              <span>{error}</span>
            </div>
          )}

          {loading ? (
            <LoadingSkeleton count={6} />
          ) : players.length === 0 ? (
            <EmptyState
              icon={User}
              title={hasFilters ? 'No matching players' : 'No players yet'}
              reason={
                hasFilters
                  ? 'Try adjusting your search or role filters.'
                  : 'Complete your profile so captains can find you.'
              }
              primaryAction={
                hasFilters
                  ? { label: 'Clear Filters', onClick: () => { setSearch(''); setRoleFilter(''); setNationalityFilter(''); } }
                  : { label: 'Complete My Profile', to: isAuthenticated ? '/dashboard/profile/edit' : '/register' }
              }
              secondaryAction={!hasFilters ? { label: 'Explore Teams', to: '/teams' } : undefined}
            />
          ) : (
            <div className="cards-grid">
              {players.map((p) => (
                <article key={p.id} className="team-card">
                  <div className="team-card__header">
                    <div className="team-card__crest team-card__crest--emerald">
                      {p.profileImageUrl ? (
                        <img
                          src={resolveUploadUrl(p.profileImageUrl)}
                          alt={p.fullName}
                          onError={(e) => {
                            e.currentTarget.style.display = 'none';
                            if (e.currentTarget.nextSibling) {
                              e.currentTarget.nextSibling.style.display = 'inline';
                            }
                          }}
                        />
                      ) : null}
                      <span style={{ display: p.profileImageUrl ? 'none' : 'inline' }}>
                        {getInitials(p.fullName)}
                      </span>
                    </div>
                    <div>
                      <h2 className="team-card__name">{p.fullName}</h2>
                      <p className="team-card__location">
                        {p.playingRole} {p.nationality ? `• ${p.nationality}` : ''}
                      </p>
                    </div>
                  </div>

                  <div className="team-card__meta">
                    <div className="team-card__stat">
                      <span className="team-card__stat-label">Batting</span>
                      <span className="team-card__stat-value">{p.battingStyle || '—'}</span>
                    </div>
                    <div className="team-card__stat">
                      <span className="team-card__stat-label">Jersey</span>
                      <span className="team-card__stat-value">
                        {p.jerseyNumber ? `#${p.jerseyNumber}` : '—'}
                      </span>
                    </div>
                    <div className="team-card__stat">
                      <span className="team-card__stat-label">Team</span>
                      <span className="team-card__stat-value">{p.currentTeamName || 'Free Agent'}</span>
                    </div>
                  </div>

                  <div className="team-card__footer">
                    <Link to={`/players/${p.id}`} className="btn btn-outline-accent">
                      View Player <ArrowUpRight size={15} />
                    </Link>
                    {isAdmin && (
                      <button
                        type="button"
                        className="btn btn-ghost"
                        onClick={() => handleDelete(p.id, p.fullName)}
                        aria-label={`Delete ${p.fullName}`}
                      >
                        <Trash2 size={15} />
                      </button>
                    )}
                  </div>
                </article>
              ))}
            </div>
          )}
        </div>
      </section>
    </>
  );
}
