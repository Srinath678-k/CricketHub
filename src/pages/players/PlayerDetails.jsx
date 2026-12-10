import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  Activity,
  ArrowLeft,
  Award,
  Bell,
  BellOff,
  CheckCircle2,
  Download,
  Pencil,
  Save,
  Trash2,
  Trophy,
  User,
  X,
} from 'lucide-react';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import FormInput from '../../components/FormInput';
import StatCard from '../../components/dashboard/StatCard';
import { useAuth } from '../../context/AuthContext';
import { getInitials, PLAYER_ROLES } from '../../utils/cricketConstants';
import { exportPlayerReport } from '../../utils/reportExport';
import {
  deletePlayer,
  fetchPlayerById,
  updatePlayer,
} from '../../services/api/playersApi';
import {
  fetchPlayerMatchHistoryPaged,
  fetchPlayerStatistics,
} from '../../services/api/analyticsApi';
import { fetchTournaments } from '../../services/api/tournamentsApi';
import PlayerAnalyticsCharts from '../../components/PlayerAnalyticsCharts';
import { fetchPlayerRankingHistory } from '../../services/api/rankingsApi';
import {
  fetchFollowingApi,
  followPlayerApi,
  unfollowPlayerApi,
} from '../../services/api/notificationsApi';
import { recordUserActivityApi, resolveUploadUrl } from '../../services/api/userProfileApi';
import '../../styles/profile.css';
import '../../styles/dashboard.css';
import '../../styles/statistics.css';
import '../../styles/points-table.css';

export default function PlayerDetails() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { isAdmin, isAuthenticated } = useAuth();

  const [player, setPlayer] = useState(null);
  const [careerStats, setCareerStats] = useState(null);
  const [matchHistory, setMatchHistory] = useState([]);
  const [historyMeta, setHistoryMeta] = useState({ page: 0, totalPages: 0, totalElements: 0 });
  const [historyPage, setHistoryPage] = useState(0);
  const [tournaments, setTournaments] = useState([]);
  const [rankingHistory, setRankingHistory] = useState(null);
  const [rankingCategory, setRankingCategory] = useState('BATTING');
  const [formatFilter, setFormatFilter] = useState('');
  const [seasonFilter, setSeasonFilter] = useState('');
  const [tournamentFilter, setTournamentFilter] = useState('');
  const [startDateFilter, setStartDateFilter] = useState('');
  const [endDateFilter, setEndDateFilter] = useState('');
  const [isFollowingPlayer, setIsFollowingPlayer] = useState(false);

  useEffect(() => {
    fetchTournaments({ size: 50 })
      .then((res) => setTournaments(res?.items || []))
      .catch(() => setTournaments([]));
  }, []);

  useEffect(() => {
    setHistoryPage(0);
  }, [formatFilter, seasonFilter, tournamentFilter, startDateFilter, endDateFilter, id]);

  useEffect(() => {
    if (!isAuthenticated || !id) return;
    fetchFollowingApi()
      .then((res) => {
        const match = (res?.players || []).some((p) => String(p.id) === String(id));
        setIsFollowingPlayer(match);
      })
      .catch(() => {});
  }, [isAuthenticated, id]);

  const handleToggleFollowPlayer = async () => {
    if (!isAuthenticated) return;
    try {
      if (isFollowingPlayer) {
        await unfollowPlayerApi(id);
        setIsFollowingPlayer(false);
      } else {
        await followPlayerApi(id);
        setIsFollowingPlayer(true);
      }
    } catch (err) {
      setActionError(err.normalizedMessage || 'Unable to update follow status.');
    }
  };

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [actionError, setActionError] = useState('');
  const [avatarBroken, setAvatarBroken] = useState(false);
  const [isEditing, setIsEditing] = useState(false);
  const [editValues, setEditValues] = useState({});
  const [feedback, setFeedback] = useState('');

  useEffect(() => {
    let active = true;
    setLoading(true);
    const params = {
      format: formatFilter || undefined,
      season: seasonFilter.trim() || undefined,
      tournamentId: tournamentFilter ? Number(tournamentFilter) : undefined,
      startDate: startDateFilter || undefined,
      endDate: endDateFilter || undefined,
    };

    Promise.all([
      fetchPlayerById(id),
      fetchPlayerStatistics(id, params).catch(() => null),
      fetchPlayerMatchHistoryPaged(id, { ...params, page: historyPage, size: 8 }).catch(() => null),
      fetchPlayerRankingHistory(id, {
        category: rankingCategory,
        format: formatFilter || 'OVERALL',
      }).catch(() => null),
    ])
      .then(([playerData, statsData, historyPaged, rankData]) => {
        if (!active) return;
        setPlayer(playerData);
        setCareerStats(statsData);
        setMatchHistory(Array.isArray(historyPaged?.items) ? historyPaged.items : []);
        setHistoryMeta({
          page: historyPaged?.page ?? 0,
          totalPages: historyPaged?.totalPages ?? 0,
          totalElements: historyPaged?.totalElements ?? 0,
        });
        setRankingHistory(rankData);
        if (isAuthenticated && playerData?.id) {
          recordUserActivityApi({
            entityType: 'PLAYER',
            entityId: playerData.id,
            entityTitle: playerData.fullName,
            targetLink: `/players/${playerData.id}`,
          }).catch(() => {});
        }
        setEditValues({
          fullName: playerData.fullName || '',
          nationality: playerData.nationality || '',
          playingRole: playerData.playingRole || 'All-rounder',
          battingStyle: playerData.battingStyle || '',
          bowlingStyle: playerData.bowlingStyle || '',
          jerseyNumber: playerData.jerseyNumber || '',
          bio: playerData.bio || '',
        });
      })
      .catch((err) => {
        if (active) setError(err.normalizedMessage || 'Player not found.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [id, formatFilter, seasonFilter, tournamentFilter, startDateFilter, endDateFilter, historyPage, rankingCategory]);

  const handleSave = async (e) => {
    e.preventDefault();
    try {
      const updated = await updatePlayer(id, {
        ...editValues,
        jerseyNumber: editValues.jerseyNumber ? Number(editValues.jerseyNumber) : null,
      });
      setPlayer(updated);
      setIsEditing(false);
      setFeedback('Player updated successfully.');
    } catch (err) {
      setActionError(err.normalizedMessage || 'Failed to update player.');
    }
  };

  const handleDelete = async () => {
    if (!window.confirm(`Delete player "${player.fullName}"?`)) return;
    try {
      await deletePlayer(id);
      navigate('/players');
    } catch (err) {
      setActionError(err.normalizedMessage || 'Failed to delete player.');
    }
  };

  const bat = careerStats?.batting;
  const bowl = careerStats?.bowling;

  return (
    <section className="section">
      <div className="container" style={{ display: 'flex', flexDirection: 'column', gap: '1.5rem' }}>
        <div>
          <Link to="/players" className="btn btn-ghost">
            <ArrowLeft size={16} /> Back to Players
          </Link>
        </div>

        {loading ? (
          <LoadingSkeleton count={3} />
        ) : error || !player ? (
          <div className="empty-state">
            <div className="empty-state__icon">
              <User size={26} />
            </div>
            <h1 className="empty-state__title">Player Not Found</h1>
            <p className="empty-state__desc">{error || 'Unable to load player details.'}</p>
            <Link to="/players" className="btn btn-primary">
              Return to Players
            </Link>
          </div>
        ) : (
          <>
            {actionError && (
              <div className="auth-alert auth-alert--error" role="alert">
                <AlertCircle size={18} className="auth-alert__icon" />
                <span>{actionError}</span>
              </div>
            )}
            {feedback && (
              <div className="auth-alert auth-alert--success" role="status">
                <CheckCircle2 size={18} className="auth-alert__icon" />
                <span>{feedback}</span>
              </div>
            )}

            <div className="profile-hero-card">
              <div className="profile-hero-card__identity">
                <div className="profile-avatar-lg">
                  {!avatarBroken && resolveUploadUrl(player.profileImageUrl || player.avatarUrl) ? (
                    <img
                      src={resolveUploadUrl(player.profileImageUrl || player.avatarUrl)}
                      alt={player.fullName}
                      onError={() => setAvatarBroken(true)}
                    />
                  ) : (
                    getInitials(player.fullName)
                  )}
                </div>
                <div>
                  <h1 className="profile-hero-card__name">{player.fullName}</h1>
                  <p className="profile-hero-card__role">
                    {player.playingRole} {player.nationality ? `• ${player.nationality}` : ''}
                    {player.currentTeamName ? ` • ${player.currentTeamName}` : ''}
                  </p>
                  <div className="profile-summary__badges">
                    <span className="dash-badge">{player.active ? 'Active' : 'Inactive'}</span>
                    <span className="dash-badge dash-badge--neutral">
                      {player.availability || 'AVAILABLE'}
                    </span>
                    {player.jerseyNumber && (
                      <span className="dash-badge dash-badge--neutral">#{player.jerseyNumber}</span>
                    )}
                    {player.battingStyle && (
                      <span className="dash-badge dash-badge--neutral">{player.battingStyle}</span>
                    )}
                    {player.bowlingStyle && (
                      <span className="dash-badge dash-badge--neutral">{player.bowlingStyle}</span>
                    )}
                  </div>
                </div>
              </div>

              <div style={{ display: 'flex', gap: '0.65rem', flexWrap: 'wrap' }}>
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => exportPlayerReport(player, careerStats, matchHistory)}
                >
                  <Download size={16} /> Performance Report
                </button>
                {isAuthenticated && (
                  <button
                    type="button"
                    className={`btn ${isFollowingPlayer ? 'btn-secondary' : 'btn-outline-accent'}`}
                    onClick={handleToggleFollowPlayer}
                  >
                    {isFollowingPlayer ? <BellOff size={16} /> : <Bell size={16} />}
                    {isFollowingPlayer ? 'Following' : 'Follow Player'}
                  </button>
                )}
                {isAdmin && (
                  <>
                    <button
                      type="button"
                      className="btn btn-secondary"
                      onClick={() => setIsEditing((p) => !p)}
                    >
                      {isEditing ? <X size={16} /> : <Pencil size={16} />}
                      {isEditing ? 'Cancel' : 'Edit Player'}
                    </button>
                    <button type="button" className="btn btn-ghost" onClick={handleDelete}>
                      <Trash2 size={16} /> Delete
                    </button>
                  </>
                )}
              </div>
            </div>

            {isEditing && (
              <form className="dash-panel" onSubmit={handleSave}>
                <h2 className="dash-panel__title">Edit Player</h2>
                <div className="form-grid-2">
                  <FormInput
                    id="edit-pl-name"
                    label="Full Name"
                    value={editValues.fullName}
                    onChange={(e) => setEditValues((p) => ({ ...p, fullName: e.target.value }))}
                    required
                  />
                  <FormInput
                    id="edit-pl-nat"
                    label="Nationality"
                    value={editValues.nationality}
                    onChange={(e) => setEditValues((p) => ({ ...p, nationality: e.target.value }))}
                  />
                  <div className="form-field">
                    <label htmlFor="edit-pl-role" className="form-field__label">
                      Playing Role
                    </label>
                    <select
                      id="edit-pl-role"
                      value={editValues.playingRole}
                      onChange={(e) => setEditValues((p) => ({ ...p, playingRole: e.target.value }))}
                      className="form-field__select"
                    >
                      {PLAYER_ROLES.map((r) => (
                        <option key={r} value={r}>
                          {r}
                        </option>
                      ))}
                    </select>
                  </div>
                  <FormInput
                    id="edit-pl-bat"
                    label="Batting Style"
                    value={editValues.battingStyle}
                    onChange={(e) => setEditValues((p) => ({ ...p, battingStyle: e.target.value }))}
                  />
                  <FormInput
                    id="edit-pl-bowl"
                    label="Bowling Style"
                    value={editValues.bowlingStyle}
                    onChange={(e) => setEditValues((p) => ({ ...p, bowlingStyle: e.target.value }))}
                  />
                  <FormInput
                    id="edit-pl-jersey"
                    type="number"
                    label="Jersey Number"
                    value={editValues.jerseyNumber}
                    onChange={(e) => setEditValues((p) => ({ ...p, jerseyNumber: e.target.value }))}
                  />
                </div>
                <div className="edit-form-actions">
                  <button type="submit" className="btn btn-primary">
                    <Save size={16} /> Save Player
                  </button>
                </div>
              </form>
            )}

            {/* Career Filters */}
            <div className="teams-toolbar" style={{ marginBottom: 0 }}>
              <div
                className="teams-filter-grid"
                style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(160px, 1fr))' }}
              >
                <select
                  value={formatFilter}
                  onChange={(e) => setFormatFilter(e.target.value)}
                  aria-label="Filter career stats by format"
                  className="teams-filter-select"
                >
                  <option value="">All Formats (T20, ODI, Test)</option>
                  <option value="T20">T20</option>
                  <option value="ODI">ODI</option>
                  <option value="Test">Test</option>
                  <option value="T10">T10</option>
                </select>

                <select
                  value={tournamentFilter}
                  onChange={(e) => setTournamentFilter(e.target.value)}
                  aria-label="Filter career stats by tournament"
                  className="teams-filter-select"
                >
                  <option value="">All Tournaments</option>
                  {tournaments.map((t) => (
                    <option key={t.id} value={t.id}>
                      {t.name}
                    </option>
                  ))}
                </select>

                <input
                  type="text"
                  value={seasonFilter}
                  onChange={(e) => setSeasonFilter(e.target.value)}
                  placeholder="Season (e.g. 2026)"
                  aria-label="Filter by season"
                  className="teams-filter-select"
                />

                <input
                  type="date"
                  value={startDateFilter}
                  onChange={(e) => setStartDateFilter(e.target.value)}
                  aria-label="Filter from start date"
                  className="teams-filter-select"
                />

                <input
                  type="date"
                  value={endDateFilter}
                  onChange={(e) => setEndDateFilter(e.target.value)}
                  aria-label="Filter to end date"
                  className="teams-filter-select"
                />
              </div>
            </div>

            {/* Batting Statistics */}
            <section className="dash-panel" aria-label="Career Batting Statistics">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Batting Career Statistics</h2>
                <span className="dash-badge">{bat?.matchesPlayed ?? 0} Matches</span>
              </div>
              <div className="stats-grid">
                <StatCard label="Total Runs" value={bat?.totalRuns ?? 0} note={`Innings: ${bat?.inningsPlayed ?? 0}`} icon={Trophy} />
                <StatCard label="Highest Score" value={bat?.highestScore ?? '0'} note={`Not Outs: ${bat?.notOuts ?? 0}`} icon={Award} />
                <StatCard label="Batting Average" value={bat?.battingAverage ?? 0} note={`50s: ${bat?.halfCenturies ?? 0} • 100s: ${bat?.centuries ?? 0}`} icon={Activity} />
                <StatCard label="Strike Rate" value={bat?.strikeRate ?? 0} note={`4s: ${bat?.fours ?? 0} • 6s: ${bat?.sixes ?? 0} • Ducks: ${bat?.ducks ?? 0}`} icon={Activity} />
              </div>
            </section>

            {/* Bowling Statistics */}
            <section className="dash-panel" aria-label="Career Bowling Statistics">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Bowling Career Statistics</h2>
                <span className="dash-badge">{bowl?.oversBowled ?? '0.0'} Overs</span>
              </div>
              <div className="stats-grid">
                <StatCard label="Wickets" value={bowl?.wickets ?? 0} note={`Best: ${bowl?.bestBowlingFigures ?? '0/0'}`} icon={Trophy} />
                <StatCard label="Economy Rate" value={bowl?.economyRate ?? 0} note={`Maidens: ${bowl?.maidens ?? 0}`} icon={Activity} />
                <StatCard label="Bowling Average" value={bowl?.bowlingAverage ?? 0} note={`Strike Rate: ${bowl?.bowlingStrikeRate ?? 0}`} icon={Award} />
                <StatCard
                  label="Extras & Hauls"
                  value={`${bowl?.wides ?? 0}W / ${bowl?.noBalls ?? 0}NB`}
                  note={`5W: ${bowl?.fiveWicketHauls ?? 0} • Conceded: ${bowl?.runsConceded ?? 0}`}
                  icon={Activity}
                />
              </div>
            </section>

            {/* Fielding Statistics */}
            <section className="dash-panel" aria-label="Career Fielding Statistics">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Fielding Contributions</h2>
                <span className="dash-badge dash-badge--neutral">
                  {careerStats?.fielding?.available ? 'Tracked' : 'Unavailable'}
                </span>
              </div>
              {careerStats?.fielding?.available ? (
                <div className="stats-grid">
                  <StatCard label="Catches" value={careerStats.fielding.catches ?? 0} icon={Award} />
                  <StatCard label="Run-Outs" value={careerStats.fielding.runOuts ?? 0} icon={Activity} />
                  <StatCard label="Stumpings" value={careerStats.fielding.stumpings ?? 0} icon={Trophy} />
                </div>
              ) : (
                <p className="team-card__summary">
                  {careerStats?.fielding?.note ||
                    'Individual fielder attribution (catches, run-outs, stumpings) is not recorded on delivery records in the current schema.'}
                </p>
              )}
            </section>

            {/* Format-Wise & Tournament Breakdown */}
            <div className="charts-grid charts-grid--equal">
              <section className="dash-panel" aria-label="Format-wise Career Breakdown">
                <div className="dash-panel__header">
                  <h2 className="dash-panel__title">Format-Wise Career Breakdown</h2>
                </div>
                {!careerStats?.formatBreakdown?.length ? (
                  <p className="team-card__summary">No completed match records for format breakdown.</p>
                ) : (
                  <div className="points-table-wrap">
                    <table className="points-table">
                      <thead>
                        <tr>
                          <th>Format</th>
                          <th className="num">Mat</th>
                          <th className="num">Runs</th>
                          <th className="num">Avg</th>
                          <th className="num">SR</th>
                          <th className="num">Wkts</th>
                          <th className="num">Econ</th>
                        </tr>
                      </thead>
                      <tbody>
                        {careerStats.formatBreakdown.map((f) => (
                          <tr key={f.format}>
                            <td><strong>{f.format}</strong></td>
                            <td className="num">{f.matches}</td>
                            <td className="num points-total">{f.runs}</td>
                            <td className="num">{f.battingAverage}</td>
                            <td className="num">{f.strikeRate}</td>
                            <td className="num">{f.wickets}</td>
                            <td className="num">{f.economyRate}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </section>

              <section className="dash-panel" aria-label="Tournament Performances">
                <div className="dash-panel__header">
                  <h2 className="dash-panel__title">Tournament Performances</h2>
                </div>
                {!careerStats?.tournamentBreakdown?.length ? (
                  <p className="team-card__summary">No completed tournament matches recorded yet.</p>
                ) : (
                  <div className="points-table-wrap">
                    <table className="points-table">
                      <thead>
                        <tr>
                          <th>Tournament</th>
                          <th className="num">Mat</th>
                          <th className="num">Runs</th>
                          <th className="num">Avg</th>
                          <th className="num">Wkts</th>
                          <th className="num">Econ</th>
                        </tr>
                      </thead>
                      <tbody>
                        {careerStats.tournamentBreakdown.map((t) => (
                          <tr key={t.tournamentId}>
                            <td>
                              <strong>{t.tournamentName}</strong>
                              {t.season ? ` (${t.season})` : ''}
                            </td>
                            <td className="num">{t.matches}</td>
                            <td className="num points-total">{t.runs}</td>
                            <td className="num">{t.battingAverage}</td>
                            <td className="num">{t.wickets}</td>
                            <td className="num">{t.economyRate}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </section>
            </div>

            {/* Performance Charts */}
            <PlayerAnalyticsCharts
              history={matchHistory}
              formatBreakdown={careerStats?.formatBreakdown || []}
            />

            {/* Ranking History */}
            <section className="dash-panel" aria-label="Player Ranking History">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Ranking History</h2>
                <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap', alignItems: 'center' }}>
                  {['BATTING', 'BOWLING', 'ALL_ROUNDER'].map((cat) => (
                    <button
                      key={cat}
                      type="button"
                      className={`btn btn-sm ${rankingCategory === cat ? 'btn-primary' : 'btn-secondary'}`}
                      onClick={() => setRankingCategory(cat)}
                    >
                      {cat.replace('_', ' ')}
                    </button>
                  ))}
                  <Link to={`/compare?players=${id}`} className="btn btn-sm btn-secondary">
                    Compare Player
                  </Link>
                </div>
              </div>

              <div className="stats-grid" style={{ marginBottom: '1rem' }}>
                <StatCard
                  label="Current Rank"
                  value={rankingHistory?.currentRank ? `#${rankingHistory.currentRank}` : 'Unranked'}
                  note={`Format: ${rankingHistory?.format || formatFilter || 'OVERALL'}`}
                  icon={Trophy}
                />
                <StatCard
                  label="Previous Rank"
                  value={rankingHistory?.previousRank ? `#${rankingHistory.previousRank}` : '—'}
                  note={`Category: ${rankingCategory.replace('_', ' ')}`}
                  icon={Award}
                />
                <StatCard
                  label="Rank Movement"
                  value={
                    rankingHistory?.rankMovement == null
                      ? '—'
                      : rankingHistory.rankMovement > 0
                        ? `+${rankingHistory.rankMovement}`
                        : `${rankingHistory.rankMovement}`
                  }
                  note="Positive indicates upward climb"
                  icon={Activity}
                />
              </div>

              {!rankingHistory?.history || rankingHistory.history.length === 0 ? (
                <p className="team-card__summary">
                  No historical ranking snapshots recorded yet for this category and format.
                </p>
              ) : (
                <div className="request-list">
                  {rankingHistory.history.map((snap, idx) => (
                    <div key={`${snap.recordedAt}-${idx}`} className="request-row">
                      <div className="request-row__info">
                        <span className="request-row__title">Rank #{snap.rankPosition}</span>
                        <span className="request-row__meta">
                          Recorded: {new Date(snap.recordedAt).toLocaleString()}
                        </span>
                      </div>
                      <div className="request-row__actions">
                        <span className="dash-badge">Rating: {snap.ratingPoints}</span>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </section>

            {/* Achievements & Milestones */}
            <section className="dash-panel" aria-label="Career Achievements">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Achievements &amp; Milestones</h2>
              </div>
              <div className="stats-grid">
                <StatCard label="Centuries (100s)" value={bat?.centuries ?? 0} note="Career 100+ knocks" icon={Trophy} />
                <StatCard label="Half-Centuries (50s)" value={bat?.halfCenturies ?? 0} note="Career 50+ knocks" icon={Award} />
                <StatCard label="5-Wicket Hauls" value={bowl?.fiveWicketHauls ?? 0} note={`10W Matches: ${bowl?.tenWicketMatchHauls ?? 0}`} icon={Trophy} />
                <StatCard label="Best Figures" value={bowl?.bestBowlingFigures ?? '0/0'} note={`Highest Score: ${bat?.highestScore ?? '0'}`} icon={Activity} />
              </div>
            </section>

            {/* Match History */}
            <section className="dash-panel" aria-label="Player Match History">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Match History ({historyMeta.totalElements})</h2>
                {historyMeta.totalPages > 1 && (
                  <div style={{ display: 'flex', gap: '0.5rem', alignItems: 'center' }}>
                    <button
                      type="button"
                      className="btn btn-sm btn-secondary"
                      disabled={historyPage <= 0}
                      onClick={() => setHistoryPage((p) => Math.max(0, p - 1))}
                    >
                      Previous
                    </button>
                    <span className="team-card__summary">
                      Page {historyMeta.page + 1} of {historyMeta.totalPages}
                    </span>
                    <button
                      type="button"
                      className="btn btn-sm btn-secondary"
                      disabled={historyPage + 1 >= historyMeta.totalPages}
                      onClick={() => setHistoryPage((p) => p + 1)}
                    >
                      Next
                    </button>
                  </div>
                )}
              </div>
              {matchHistory.length === 0 ? (
                <p className="team-card__summary">No recorded completed match innings for the selected filters.</p>
              ) : (
                <div className="request-list">
                  {matchHistory.map((m, idx) => (
                    <div key={`${m.matchId}-${idx}`} className="request-row">
                      <div className="request-row__info">
                        <Link to={`/matches/${m.matchId}`} className="request-row__title">
                          {m.matchTitle}
                        </Link>
                        <span className="request-row__meta">
                          {m.format} &bull; {m.matchDate}
                          {m.opponentName ? ` • vs ${m.opponentName}` : ''}
                          {m.tournamentName ? ` • ${m.tournamentName}` : ''}
                          {m.dismissalText ? ` • ${m.dismissalText}` : ''}
                        </span>
                      </div>
                      <div className="request-row__actions">
                        <span className="dash-badge">
                          Bat: {m.runsScored}({m.ballsFaced}){m.out ? '' : '*'}
                        </span>
                        <span className="dash-badge dash-badge--neutral">
                          Bowl: {m.wicketsTaken}/{m.runsConceded} ({m.bowlingOvers} ov)
                        </span>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </section>
          </>
        )}
      </div>
    </section>
  );
}
