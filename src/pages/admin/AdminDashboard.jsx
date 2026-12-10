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
  adminDeleteCommentApi,
  adminDeleteMatchApi,
  adminDeletePostApi,
  adminDeleteTeamApi,
  adminDeleteTournamentApi,
  fetchAdminAuditLogsApi,
  fetchAdminOverviewApi,
  fetchAdminPostsApi,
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
  { id: 'moderation', label: 'Moderation' },
  { id: 'audit', label: 'Audit Log' },
];

export default function AdminDashboard() {
  const { isAdmin } = useAuth();
  const [activeTab, setActiveTab] = useState('users');
  const [overview, setOverview] = useState(null);
  const [users, setUsers] = useState([]);
  const [teams, setTeams] = useState([]);
  const [matches, setMatches] = useState([]);
  const [tournaments, setTournaments] = useState([]);
  const [adminPosts, setAdminPosts] = useState([]);
  const [postsPage, setPostsPage] = useState(0);
  const [postsMeta, setPostsMeta] = useState({ page: 0, totalPages: 0, totalElements: 0 });
  const [auditLogs, setAuditLogs] = useState([]);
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
      const [ov, us, tm, mt, tr, postsRes, logs] = await Promise.all([
        fetchAdminOverviewApi(),
        fetchAdminUsersApi(userSearch),
        fetchTeams({ size: 50 }),
        fetchMatches({ size: 50 }),
        fetchTournaments({ size: 50 }),
        fetchAdminPostsApi({ page: postsPage, size: 30 }),
        fetchAdminAuditLogsApi(),
      ]);
      setOverview(ov);
      setUsers(us || []);
      setTeams(tm?.items || []);
      setMatches(mt?.items || []);
      setTournaments(tr?.items || []);
      const postItems = Array.isArray(postsRes) ? postsRes : postsRes?.items || [];
      setAdminPosts(postItems);
      setPostsMeta({
        page: postsRes?.page ?? 0,
        totalPages: postsRes?.totalPages ?? (postItems.length > 0 ? 1 : 0),
        totalElements: postsRes?.totalElements ?? postItems.length,
      });
      setAuditLogs(logs || []);
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to load admin console.');
    } finally {
      setLoading(false);
    }
  }, [isAdmin, userSearch, postsPage]);

  const runAdminAction = async (actionFn, successMsg) => {
    setError('');
    setFeedback('');
    try {
      await actionFn();
      setFeedback(successMsg);
      await loadAll();
    } catch (err) {
      setError(err?.normalizedMessage || err?.response?.data?.message || 'Admin action failed.');
    }
  };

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
                {users.length === 0 ? (
                  <EmptyState title="No Users Found" description="No users match your current search filter." />
                ) : users.map((u) => (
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
                        onChange={(e) => {
                          const nextRole = e.target.value;
                          runAdminAction(() => updateAdminUserRoleApi(u.id, nextRole), `Updated role for ${u.username}.`);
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
                        onClick={() =>
                          runAdminAction(
                            () => updateAdminUserStatusApi(u.id, !u.active),
                            `${u.active ? 'Blocked' : 'Unblocked'} ${u.username}.`
                          )
                        }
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
                      onClick={() => runAdminAction(() => adminDeleteTeamApi(t.id), `Deleted team ${t.name}.`)}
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
                      onClick={() => runAdminAction(() => adminDeleteMatchApi(m.id), 'Match removed.')}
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
                      onClick={() => runAdminAction(() => adminDeleteTournamentApi(tr.id), `Deleted tournament ${tr.name}.`)}
                    >
                      <Trash2 size={14} /> Delete
                    </button>
                  </div>
                ))
              )}
            </div>
          )}

          {activeTab === 'moderation' && (
            <div className="request-list">
              {adminPosts.length === 0 ? (
                <p className="team-card__summary">No community posts to moderate.</p>
              ) : (
                adminPosts.map((post) => (
                  <div key={post.id} className="request-row" style={{ flexDirection: 'column', alignItems: 'stretch', gap: '0.6rem' }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '0.75rem', flexWrap: 'wrap' }}>
                      <div className="request-row__info">
                        <span className="request-row__title">
                          {post.title || '(Untitled Post)'} &mdash; {post.authorName}
                        </span>
                        <span className="request-row__meta">
                          {post.category} &bull; {post.likesCount || 0} likes &bull; {post.commentsCount || 0} comments
                        </span>
                        <p style={{ margin: '0.35rem 0 0', fontSize: '0.9rem' }}>{post.content}</p>
                      </div>
                      <button
                        type="button"
                        className="btn btn-sm btn-ghost"
                        onClick={() => runAdminAction(() => adminDeletePostApi(post.id), `Removed post #${post.id}.`)}
                      >
                        <Trash2 size={14} /> Remove Post
                      </button>
                    </div>
                    {(post.comments || []).length > 0 && (
                      <div style={{ paddingLeft: '0.75rem', borderLeft: '2px solid var(--border-subtle)', display: 'flex', flexDirection: 'column', gap: '0.35rem' }}>
                        {post.comments.map((c) => (
                          <div key={c.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '0.5rem', fontSize: '0.85rem' }}>
                            <span><strong>{c.authorName}:</strong> {c.content}</span>
                            <button
                              type="button"
                              className="btn btn-sm btn-ghost"
                              onClick={() => runAdminAction(() => adminDeleteCommentApi(c.id), `Removed comment #${c.id}.`)}
                            >
                              <Trash2 size={12} /> Remove
                            </button>
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                ))
              )}
              {postsMeta.totalPages > 1 && (
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: '0.75rem' }}>
                  <button
                    type="button"
                    className="btn btn-sm btn-secondary"
                    disabled={postsPage <= 0}
                    onClick={() => setPostsPage((p) => Math.max(0, p - 1))}
                  >
                    Previous
                  </button>
                  <span className="team-card__summary">
                    Page {postsPage + 1} of {postsMeta.totalPages} ({postsMeta.totalElements} posts)
                  </span>
                  <button
                    type="button"
                    className="btn btn-sm btn-secondary"
                    disabled={postsPage + 1 >= postsMeta.totalPages}
                    onClick={() => setPostsPage((p) => p + 1)}
                  >
                    Next
                  </button>
                </div>
              )}
            </div>
          )}

          {activeTab === 'audit' && (
            <div className="request-list">
              {auditLogs.length === 0 ? (
                <p className="team-card__summary">No admin audit events recorded yet.</p>
              ) : (
                auditLogs.map((log) => (
                  <div key={log.id} className="request-row">
                    <div className="request-row__info">
                      <span className="request-row__title">
                        {log.action} &bull; {log.targetType} #{log.targetId}
                      </span>
                      <span className="request-row__meta">
                        By {log.adminName || log.actorUsername || 'admin'} &bull; {log.details || 'No details'} &bull;{' '}
                        {log.createdAt ? new Date(log.createdAt).toLocaleString() : ''}
                      </span>
                    </div>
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
