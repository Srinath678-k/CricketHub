import { useCallback, useEffect, useState } from 'react';
import {
  AlertCircle,
  Ban,
  CheckCircle2,
  Search,
  Shield,
  Trash2,
  Trophy,
  Users,
} from 'lucide-react';
import StatCard from '../../components/dashboard/StatCard';
import EmptyState from '../../components/EmptyState';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { useAuth } from '../../context/AuthContext';
import {
  adminDeleteMatchApi,
  adminDeleteTeamApi,
  adminDeleteTournamentApi,
  fetchAdminOverviewApi,
  fetchAdminUsersApi,
  updateAdminUserRoleApi,
  updateAdminUserStatusApi,
} from '../../services/api/adminApi';
import { fetchTeams } from '../../services/api/teamsApi';
import { fetchMatches } from '../../services/api/matchesApi';
import { fetchTournaments } from '../../services/api/tournamentsApi';
import '../../styles/dashboard.css';

const TABS = [
  { id: 'users', label: 'Users' },
  { id: 'teams', label: 'Teams' },
  { id: 'matches', label: 'Matches' },
  { id: 'tournaments', label: 'Tournaments' },
];

export default function AdminDashboard() {
  const { isAdmin } = useAuth();
  const [activeTab, setActiveTab] = useState('users');
  const [overview, setOverview] = useState(null);
  const [users, setUsers] = useState([]);
  const [teams, setTeams] = useState([]);
  const [matches, setMatches] = useState([]);
  const [tournaments, setTournaments] = useState([]);
  const [userSearch, setUserSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');

  const loadAll = useCallback(async () => {
    if (!isAdmin) {
      setLoading(false);
      return;
    }
    setLoading(true);
    setError('');
    try {
      const [ov, us, tm, mt, tr] = await Promise.all([
        fetchAdminOverviewApi(),
        fetchAdminUsersApi(userSearch),
        fetchTeams({ size: 50 }),
        fetchMatches({ size: 50 }),
        fetchTournaments({ size: 50 }),
      ]);
      setOverview(ov);
      setUsers(us || []);
      setTeams(tm?.items || []);
      setMatches(mt?.items || []);
      setTournaments(tr?.items || []);
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to load admin console.');
    } finally {
      setLoading(false);
    }
  }, [isAdmin, userSearch]);

  useEffect(() => {
    const timer = setTimeout(loadAll, 200);
    return () => clearTimeout(timer);
  }, [loadAll]);

  if (!isAdmin) {
    return (
      <EmptyState
        icon={Shield}
        title="Administrator Access Required"
        reason="This area is restricted to CricketHub administrators."
        primaryAction={{ label: 'Back to Dashboard', to: '/dashboard' }}
      />
    );
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
      {error && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={18} className="auth-alert__icon" />
          <span>{error}</span>
        </div>
      )}

      {feedback && (
        <div className="auth-alert auth-alert--success" role="status">
          <CheckCircle2 size={18} className="auth-alert__icon" />
          <span>{feedback}</span>
        </div>
      )}

      {overview && (
        <div className="stats-grid">
          <StatCard label="Total Users" value={overview.totalUsers} note={`+${overview.usersLast7Days} last 7d`} icon={Users} />
          <StatCard label="Total Teams" value={overview.totalTeams} note={`Players: ${overview.totalPlayers}`} icon={Shield} />
          <StatCard label="Total Matches" value={overview.totalMatches} note={`Live: ${overview.activeMatches}`} icon={Trophy} />
          <StatCard label="Tournaments" value={overview.totalTournaments} note={`+${overview.matchesLast7Days} matches 7d`} icon={Trophy} />
        </div>
      )}

      <div className="team-tabs" role="tablist">
        {TABS.map((t) => (
          <button
            key={t.id}
            type="button"
            role="tab"
            aria-selected={activeTab === t.id}
            onClick={() => setActiveTab(t.id)}
            className={`team-tab ${activeTab === t.id ? 'team-tab--active' : ''}`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {loading ? (
        <LoadingSkeleton count={3} />
      ) : (
        <div className="dash-panel">
          {activeTab === 'users' && (
            <>
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Users ({users.length})</h2>
                <div className="teams-search-wrap" style={{ maxWidth: '280px' }}>
                  <Search size={16} className="teams-search-icon" />
                  <input
                    type="search"
                    className="teams-search-input"
                    placeholder="Search users..."
                    value={userSearch}
                    onChange={(e) => setUserSearch(e.target.value)}
                  />
                </div>
              </div>
              <div className="request-list">
                {users.map((u) => (
                  <div key={u.id} className="request-row">
                    <div className="request-row__info">
                      <span className="request-row__title">{u.fullName} (@{u.username})</span>
                      <span className="request-row__meta">{u.email} &bull; {u.active ? 'Active' : 'Blocked'}</span>
                    </div>
                    <div className="request-row__actions">
                      <select
                        className="teams-filter-select"
                        value={u.accountRole}
                        aria-label={`Role for ${u.username}`}
                        onChange={async (e) => {
                          await updateAdminUserRoleApi(u.id, e.target.value);
                          setFeedback(`Updated role for ${u.username}.`);
                          loadAll();
                        }}
                      >
                        <option value="PLAYER">PLAYER</option>
                        <option value="CAPTAIN">CAPTAIN</option>
                        <option value="ORGANIZER">ORGANIZER</option>
                        <option value="ADMIN">ADMIN</option>
                      </select>
                      <button
                        type="button"
                        className="btn btn-sm btn-secondary"
                        onClick={async () => {
                          await updateAdminUserStatusApi(u.id, !u.active);
                          setFeedback(`${u.active ? 'Blocked' : 'Unblocked'} ${u.username}.`);
                          loadAll();
                        }}
                      >
                        <Ban size={14} /> {u.active ? 'Block' : 'Unblock'}
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </>
          )}

          {activeTab === 'teams' && (
            <div className="request-list">
              {teams.length === 0 ? (
                <p className="team-card__summary">No teams registered.</p>
              ) : (
                teams.map((t) => (
                  <div key={t.id} className="request-row">
                    <div className="request-row__info">
                      <span className="request-row__title">{t.name} ({t.shortCode})</span>
                      <span className="request-row__meta">{t.location} &bull; {t.format}</span>
                    </div>
                    <button
                      type="button"
                      className="btn btn-sm btn-ghost"
                      onClick={async () => {
                        await adminDeleteTeamApi(t.id);
                        setFeedback(`Deleted team ${t.name}.`);
                        loadAll();
                      }}
                    >
                      <Trash2 size={14} /> Delete
                    </button>
                  </div>
                ))
              )}
            </div>
          )}

          {activeTab === 'matches' && (
            <div className="request-list">
              {matches.length === 0 ? (
                <p className="team-card__summary">No matches scheduled.</p>
              ) : (
                matches.map((m) => (
                  <div key={m.id} className="request-row">
                    <div className="request-row__info">
                      <span className="request-row__title">{m.team1Name} vs {m.team2Name}</span>
                      <span className="request-row__meta">{m.matchDate} &bull; {m.status}</span>
                    </div>
                    <button
                      type="button"
                      className="btn btn-sm btn-ghost"
                      onClick={async () => {
                        await adminDeleteMatchApi(m.id);
                        setFeedback('Match removed.');
                        loadAll();
                      }}
                    >
                      <Trash2 size={14} /> Delete
                    </button>
                  </div>
                ))
              )}
            </div>
          )}

          {activeTab === 'tournaments' && (
            <div className="request-list">
              {tournaments.length === 0 ? (
                <p className="team-card__summary">No tournaments created.</p>
              ) : (
                tournaments.map((tr) => (
                  <div key={tr.id} className="request-row">
                    <div className="request-row__info">
                      <span className="request-row__title">{tr.name}</span>
                      <span className="request-row__meta">{tr.format} &bull; {tr.status}</span>
                    </div>
                    <button
                      type="button"
                      className="btn btn-sm btn-ghost"
                      onClick={async () => {
                        await adminDeleteTournamentApi(tr.id);
                        setFeedback(`Deleted tournament ${tr.name}.`);
                        loadAll();
                      }}
                    >
                      <Trash2 size={14} /> Delete
                    </button>
                  </div>
                ))
              )}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
