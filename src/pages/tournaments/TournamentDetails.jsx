import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  AlertCircle,
  ArrowLeft,
  Bell,
  BellOff,
  Calendar,
  CheckCircle2,
  Plus,
  Radio,
  Trophy,
  XCircle,
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import PointsTable from '../../components/tournaments/PointsTable';
import KnockoutBracket from '../../components/tournaments/KnockoutBracket';
import { fetchFollowingApi } from '../../services/api/notificationsApi';
import {
  followTournamentApi,
  recordUserActivityApi,
  unfollowTournamentApi,
} from '../../services/api/userProfileApi';
import {
  createTournamentFixtureApi,
  fetchTournamentBracketApi,
  fetchTournamentById,
  fetchTournamentFixturesApi,
  fetchTournamentOverviewApi,
  fetchTournamentPointsTableApi,
  updateFixtureApi,
} from '../../services/api/tournamentsApi';
import { fetchTeams } from '../../services/api/teamsApi';
import { fetchTopPerformers } from '../../services/api/rankingsApi';
import { subscribeToTournamentStandings } from '../../services/liveSocketService';
import '../../styles/tournament-details.css';

const TABS = [
  { id: 'overview', label: 'Overview' },
  { id: 'teams', label: 'Registered Teams' },
  { id: 'fixtures', label: 'Fixtures' },
  { id: 'points', label: 'Points Table' },
  { id: 'bracket', label: 'Knockout Bracket' },
  { id: 'leaders', label: 'Leaders & Stats' },
  { id: 'results', label: 'Results' },
];

export default function TournamentDetails() {
  const { id } = useParams();
  const { isAuthenticated, isAdmin } = useAuth();

  const [tournament, setTournament] = useState(null);
  const [overview, setOverview] = useState(null);
  const [fixtures, setFixtures] = useState([]);
  const [pointsData, setPointsData] = useState(null);
  const [bracket, setBracket] = useState(null);
  const [leaders, setLeaders] = useState(null);
  const [allTeams, setAllTeams] = useState([]);

  const [activeTab, setActiveTab] = useState('overview');
  const [statusFilter, setStatusFilter] = useState('');
  const [teamFilter, setTeamFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState({ type: '', message: '' });
  const [isFollowingTournament, setIsFollowingTournament] = useState(false);

  const [showAddFixture, setShowAddFixture] = useState(false);
  const [newFixture, setNewFixture] = useState({
    team1Id: '',
    team2Id: '',
    matchDate: '',
    matchTime: '19:30',
    venue: '',
    stage: 'LEAGUE',
  });

  const loadTournamentData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [tourData, overData, fixData, ptsData, brkData, topData] = await Promise.all([
        fetchTournamentById(id),
        fetchTournamentOverviewApi(id).catch(() => null),
        fetchTournamentFixturesApi(id).catch(() => []),
        fetchTournamentPointsTableApi(id).catch(() => null),
        fetchTournamentBracketApi(id).catch(() => null),
        fetchTopPerformers({ tournamentId: Number(id) }).catch(() => null),
      ]);
      setTournament(tourData);
      setOverview(overData);
      setFixtures(Array.isArray(fixData) ? fixData : []);
      setPointsData(ptsData);
      setBracket(brkData);
      setLeaders(topData);
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to load tournament details.');
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    loadTournamentData();
  }, [loadTournamentData]);

  useEffect(() => {
    if (!isAdmin) return;
    fetchTeams({ size: 50 })
      .then((res) => setAllTeams(res?.items || []))
      .catch(() => setAllTeams([]));
  }, [isAdmin]);

  useEffect(() => {
    if (!isAuthenticated || !tournament) return;
    fetchFollowingApi()
      .then((res) => {
        setIsFollowingTournament(
          (res?.tournaments || []).some((t) => String(t.id) === String(id))
        );
      })
      .catch(() => {});

    const numericId = Number(id);
    if (Number.isFinite(numericId) && numericId > 0) {
      recordUserActivityApi({
        entityType: 'TOURNAMENT',
        entityId: numericId,
        entityTitle: tournament.name,
        targetLink: `/tournaments/${id}`,
      }).catch(() => {});
    }
  }, [isAuthenticated, id, tournament]);

  useEffect(() => {
    const numericId = Number(id);
    if (!Number.isFinite(numericId) || numericId <= 0) return undefined;
    const unsubscribe = subscribeToTournamentStandings(id, (updatedTable) => {
      if (updatedTable) {
        setPointsData(updatedTable);
        fetchTournamentOverviewApi(id).then(setOverview).catch(() => {});
        fetchTournamentFixturesApi(id).then(setFixtures).catch(() => {});
        fetchTournamentBracketApi(id).then(setBracket).catch(() => {});
      }
    });
    return () => unsubscribe();
  }, [id]);

  const handleToggleFollowTournament = async () => {
    if (!isAuthenticated) return;
    try {
      if (isFollowingTournament) {
        await unfollowTournamentApi(id);
        setIsFollowingTournament(false);
      } else {
        await followTournamentApi(id);
        setIsFollowingTournament(true);
      }
    } catch (err) {
      setFeedback({ type: 'error', message: err.normalizedMessage || 'Unable to update follow status.' });
    }
  };

  const handleCreateFixture = async (e) => {
    e.preventDefault();
    setFeedback({ type: '', message: '' });
    try {
      await createTournamentFixtureApi(id, {
        team1Id: Number(newFixture.team1Id),
        team2Id: Number(newFixture.team2Id),
        matchDate: newFixture.matchDate,
        matchTime: newFixture.matchTime,
        venue: newFixture.venue,
        stage: newFixture.stage,
      });
      setShowAddFixture(false);
      setFeedback({ type: 'success', message: 'Fixture created and scheduled.' });
      loadTournamentData();
    } catch (err) {
      setFeedback({ type: 'error', message: err.normalizedMessage || 'Failed to create fixture.' });
    }
  };

  const handleCancelFixture = async (fixtureId) => {
    try {
      await updateFixtureApi(fixtureId, {
        status: 'CANCELLED',
        cancellationReason: 'Cancelled by tournament administrator',
      });
      setFeedback({ type: 'success', message: 'Fixture cancelled.' });
      loadTournamentData();
    } catch (err) {
      setFeedback({ type: 'error', message: err.normalizedMessage || 'Failed to cancel fixture.' });
    }
  };

  const filteredFixtures = useMemo(() => {
    return fixtures.filter((f) => {
      if (statusFilter && f.status?.toUpperCase() !== statusFilter) return false;
      if (
        teamFilter &&
        String(f.team1Id) !== teamFilter &&
        String(f.team2Id) !== teamFilter
      ) {
        return false;
      }
      return true;
    });
  }, [fixtures, statusFilter, teamFilter]);

  const completedFixtures = useMemo(
    () => fixtures.filter((f) => f.status?.toUpperCase() === 'COMPLETED'),
    [fixtures]
  );

  if (loading) {
    return (
      <section className="section">
        <div className="container">
          <LoadingSkeleton count={3} />
        </div>
      </section>
    );
  }

  if (error || !tournament) {
    return (
      <section className="section">
        <div className="container">
          <div className="empty-state">
            <div className="empty-state__icon">
              <Trophy size={26} />
            </div>
            <h1 className="empty-state__title">Tournament Unavailable</h1>
            <p className="empty-state__desc">
              {error || 'The tournament could not be loaded.'}
            </p>
            <Link to="/tournaments" className="btn btn-primary">
              <ArrowLeft size={16} /> Back to Explore Tournaments
            </Link>
          </div>
        </div>
      </section>
    );
  }

  return (
    <section className="section">
      <div className="container" style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '0.75rem' }}>
          <Link to="/tournaments" className="btn btn-ghost">
            <ArrowLeft size={16} /> Back to Explore Tournaments
          </Link>
          {isAuthenticated && (
            <button
              type="button"
              className={`btn ${isFollowingTournament ? 'btn-secondary' : 'btn-outline-accent'}`}
              onClick={handleToggleFollowTournament}
            >
              {isFollowingTournament ? <BellOff size={16} /> : <Bell size={16} />}
              {isFollowingTournament ? 'Following Tournament' : 'Follow Tournament'}
            </button>
          )}
        </div>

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

        {/* Tournament Header */}
        <div className="dash-panel">
          <div className="dash-panel__header">
            <div>
              <h1 className="dash-panel__title" style={{ fontSize: '1.5rem' }}>{tournament.name}</h1>
              <p className="team-card__summary">
                {tournament.format} &bull; {tournament.tournamentType} &bull; {tournament.location} &bull; {tournament.startDate} to {tournament.endDate}
              </p>
            </div>
            <span className="dash-badge">{tournament.status}</span>
          </div>

          {(tournament.venueInfo || tournament.rulesSummary) && (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '0.35rem', marginTop: '0.5rem' }}>
              {tournament.venueInfo && (
                <p className="team-card__summary"><strong>Venues:</strong> {tournament.venueInfo}</p>
              )}
              {tournament.rulesSummary && (
                <p className="team-card__summary"><strong>Rules:</strong> {tournament.rulesSummary}</p>
              )}
            </div>
          )}
        </div>

        {/* Navigation Tabs */}
        <div className="team-tabs" role="tablist" aria-label="Tournament Tabs">
          {TABS.map((tab) => (
            <button
              key={tab.id}
              type="button"
              role="tab"
              aria-selected={activeTab === tab.id}
              onClick={() => setActiveTab(tab.id)}
              className={`team-tab ${activeTab === tab.id ? 'team-tab--active' : ''}`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        {/* Overview Tab */}
        {activeTab === 'overview' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Tournament Progress</h2>
                <span className="dash-badge">{overview?.progressPercent ?? 0}% Complete</span>
              </div>
              <div className="stats-grid" style={{ marginBottom: '1rem' }}>
                <div className="mobile-rank-stat">
                  <span className="mobile-rank-stat__label">Total Teams</span>
                  <span className="mobile-rank-stat__val">{overview?.totalTeams ?? tournament.participatingTeams?.length ?? 0}</span>
                </div>
                <div className="mobile-rank-stat">
                  <span className="mobile-rank-stat__label">Matches Played</span>
                  <span className="mobile-rank-stat__val">{overview?.matchesPlayed ?? 0}</span>
                </div>
                <div className="mobile-rank-stat">
                  <span className="mobile-rank-stat__label">Matches Remaining</span>
                  <span className="mobile-rank-stat__val">{overview?.matchesRemaining ?? 0}</span>
                </div>
              </div>
              <div className="completion-bar">
                <div className="completion-bar__fill" style={{ width: `${overview?.progressPercent ?? 0}%` }} />
              </div>
            </section>

            <PointsTable standings={pointsData?.standings || []} pointsMeta={pointsData} />
          </div>
        )}

        {/* Fixtures Tab */}
        {activeTab === 'fixtures' && (
          <section className="dash-panel">
            <div className="dash-panel__header">
              <h2 className="dash-panel__title">Tournament Fixtures ({filteredFixtures.length})</h2>
              {isAdmin && (
                <button
                  type="button"
                  className="btn btn-sm btn-primary"
                  onClick={() => setShowAddFixture((p) => !p)}
                >
                  <Plus size={15} /> {showAddFixture ? 'Close Form' : 'Schedule Fixture'}
                </button>
              )}
            </div>

            {showAddFixture && isAdmin && (
              <form onSubmit={handleCreateFixture} className="dash-panel" style={{ marginBottom: '1rem' }}>
                <div className="form-grid-2">
                  <div className="form-field">
                    <label className="form-field__label">Team 1</label>
                    <select
                      className="form-field__select"
                      required
                      value={newFixture.team1Id}
                      onChange={(e) => setNewFixture((p) => ({ ...p, team1Id: e.target.value }))}
                    >
                      <option value="">Select Team 1</option>
                      {allTeams.map((t) => (
                        <option key={t.id} value={t.id}>{t.name}</option>
                      ))}
                    </select>
                  </div>
                  <div className="form-field">
                    <label className="form-field__label">Team 2</label>
                    <select
                      className="form-field__select"
                      required
                      value={newFixture.team2Id}
                      onChange={(e) => setNewFixture((p) => ({ ...p, team2Id: e.target.value }))}
                    >
                      <option value="">Select Team 2</option>
                      {allTeams.map((t) => (
                        <option key={t.id} value={t.id}>{t.name}</option>
                      ))}
                    </select>
                  </div>
                  <div className="form-field">
                    <label className="form-field__label">Date</label>
                    <input
                      type="date"
                      className="form-field__input"
                      required
                      value={newFixture.matchDate}
                      onChange={(e) => setNewFixture((p) => ({ ...p, matchDate: e.target.value }))}
                    />
                  </div>
                  <div className="form-field">
                    <label className="form-field__label">Time</label>
                    <input
                      type="text"
                      className="form-field__input"
                      required
                      value={newFixture.matchTime}
                      onChange={(e) => setNewFixture((p) => ({ ...p, matchTime: e.target.value }))}
                    />
                  </div>
                  <div className="form-field">
                    <label className="form-field__label">Venue</label>
                    <input
                      type="text"
                      className="form-field__input"
                      required
                      value={newFixture.venue}
                      onChange={(e) => setNewFixture((p) => ({ ...p, venue: e.target.value }))}
                    />
                  </div>
                  <div className="form-field">
                    <label className="form-field__label">Stage</label>
                    <select
                      className="form-field__select"
                      value={newFixture.stage}
                      onChange={(e) => setNewFixture((p) => ({ ...p, stage: e.target.value }))}
                    >
                      <option value="LEAGUE">League / Group</option>
                      <option value="QUARTER_FINAL">Quarter-Final</option>
                      <option value="SEMI_FINAL">Semi-Final</option>
                      <option value="FINAL">Final</option>
                    </select>
                  </div>
                </div>
                <button type="submit" className="btn btn-primary" style={{ marginTop: '0.75rem' }}>
                  Save Fixture
                </button>
              </form>
            )}

            <div style={{ display: 'flex', gap: '0.75rem', flexWrap: 'wrap', marginBottom: '1rem' }}>
              <select
                className="teams-filter-select"
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                aria-label="Filter fixtures by status"
              >
                <option value="">All Statuses</option>
                <option value="UPCOMING">Upcoming</option>
                <option value="LIVE">Live</option>
                <option value="COMPLETED">Completed</option>
                <option value="CANCELLED">Cancelled</option>
              </select>

              <select
                className="teams-filter-select"
                value={teamFilter}
                onChange={(e) => setTeamFilter(e.target.value)}
                aria-label="Filter fixtures by team"
              >
                <option value="">All Teams</option>
                {(pointsData?.standings || []).map((row) => (
                  <option key={row.teamId} value={String(row.teamId)}>
                    {row.teamName}
                  </option>
                ))}
              </select>
            </div>

            {filteredFixtures.length === 0 ? (
              <p className="team-card__summary">No fixtures match the selected filters.</p>
            ) : (
              <div className="request-list">
                {filteredFixtures.map((f) => (
                  <div key={f.id} className="request-row">
                    <div className="request-row__info">
                      <Link to={`/matches/${f.id}`} className="request-row__title">
                        {f.team1Name} vs {f.team2Name}
                      </Link>
                      <span className="request-row__meta">
                        <Calendar size={12} /> {f.matchDate} {f.matchTime} &bull; {f.venue} &bull; {f.stage}
                      </span>
                      {f.resultSummary && (
                        <span className="request-row__meta">{f.resultSummary}</span>
                      )}
                    </div>
                    <div className="request-row__actions">
                      <span className="dash-badge dash-badge--neutral">{f.status}</span>
                      {f.status === 'LIVE' && (
                        <Link to={`/matches/${f.id}/live`} className="btn btn-sm btn-primary">
                          <Radio size={13} /> Live
                        </Link>
                      )}
                      {isAdmin && f.status === 'UPCOMING' && (
                        <button
                          type="button"
                          className="btn btn-sm btn-ghost"
                          onClick={() => handleCancelFixture(f.id)}
                          aria-label={`Cancel fixture ${f.matchTitle}`}
                        >
                          <XCircle size={14} /> Cancel
                        </button>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </section>
        )}

        {/* Points Table Tab */}
        {activeTab === 'points' && (
          <PointsTable standings={pointsData?.standings || []} pointsMeta={pointsData} />
        )}

        {/* Knockout Bracket Tab */}
        {activeTab === 'bracket' && <KnockoutBracket bracket={bracket} />}

        {/* Registered Teams Tab */}
        {activeTab === 'teams' && (
          <section className="dash-panel">
            <div className="dash-panel__header">
              <h2 className="dash-panel__title">
                Registered Teams ({(tournament.participatingTeams || []).length} / {tournament.maxTeams || '—'})
              </h2>
              {isAuthenticated && (
                <Link to={`/tournaments/${id}/register`} className="btn btn-sm btn-primary">
                  <Plus size={15} /> Register Team
                </Link>
              )}
            </div>
            {(tournament.participatingTeams || []).length === 0 ? (
              <p className="team-card__summary">No teams registered for this tournament yet.</p>
            ) : (
              <div className="request-list">
                {tournament.participatingTeams.map((team) => (
                  <div key={team.id} className="request-row">
                    <div className="request-row__info">
                      <Link to={`/teams/${team.id}`} className="request-row__title">
                        {team.name}
                      </Link>
                      <span className="request-row__meta">
                        {team.shortCode || 'TM'} &bull; {team.location || team.country || 'Club Squad'}
                      </span>
                    </div>
                    <Link to={`/teams/${team.id}`} className="btn btn-sm btn-secondary">
                      View Team
                    </Link>
                  </div>
                ))}
              </div>
            )}
          </section>
        )}

        {/* Leaders & Stats Tab */}
        {activeTab === 'leaders' && (
          <div className="cards-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))' }}>
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Top Run Scorers</h2>
              </div>
              {!(leaders?.topBatters || []).length ? (
                <p className="team-card__summary">No completed batting records in this tournament yet.</p>
              ) : (
                <div className="request-list">
                  {leaders.topBatters.map((p) => (
                    <div key={p.playerId} className="request-row">
                      <div className="request-row__info">
                        <Link to={`/players/${p.playerId}`} className="request-row__title">
                          {p.playerName}
                        </Link>
                        <span className="request-row__meta">{p.teamName || p.nationality || 'CricketHub'}</span>
                      </div>
                      <span className="dash-badge">{p.runs} runs</span>
                    </div>
                  ))}
                </div>
              )}
            </section>

            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Top Wicket Takers</h2>
              </div>
              {!(leaders?.topBowlers || []).length ? (
                <p className="team-card__summary">No completed bowling records in this tournament yet.</p>
              ) : (
                <div className="request-list">
                  {leaders.topBowlers.map((p) => (
                    <div key={p.playerId} className="request-row">
                      <div className="request-row__info">
                        <Link to={`/players/${p.playerId}`} className="request-row__title">
                          {p.playerName}
                        </Link>
                        <span className="request-row__meta">{p.teamName || p.nationality || 'CricketHub'}</span>
                      </div>
                      <span className="dash-badge dash-badge--neutral">{p.wickets} wkts</span>
                    </div>
                  ))}
                </div>
              )}
            </section>
          </div>
        )}

        {/* Results Tab */}
        {activeTab === 'results' && (
          <section className="dash-panel">
            <div className="dash-panel__header">
              <h2 className="dash-panel__title">Completed Results ({completedFixtures.length})</h2>
            </div>
            {completedFixtures.length === 0 ? (
              <p className="team-card__summary">No completed matches in this tournament yet.</p>
            ) : (
              <div className="request-list">
                {completedFixtures.map((f) => (
                  <div key={f.id} className="request-row">
                    <div className="request-row__info">
                      <Link to={`/matches/${f.id}`} className="request-row__title">
                        {f.team1Name} vs {f.team2Name}
                      </Link>
                      <span className="request-row__meta">
                        {f.resultSummary || 'Completed'} &bull; {f.matchDate}
                      </span>
                    </div>
                    <Link to={`/matches/${f.id}`} className="btn btn-sm btn-secondary">
                      Scorecard
                    </Link>
                  </div>
                ))}
              </div>
            )}
          </section>
        )}
      </div>
    </section>
  );
}
