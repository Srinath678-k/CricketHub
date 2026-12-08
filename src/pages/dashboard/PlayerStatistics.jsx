import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  AlertCircle,
  Award,
  BarChart3,
  Flame,
  Shield,
  Target,
  TrendingUp,
  Trophy,
} from 'lucide-react';
import StatCard from '../../components/dashboard/StatCard';
import EmptyState from '../../components/EmptyState';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { useAuth } from '../../context/AuthContext';
import { fetchMyPlayerProfileApi } from '../../services/api/playersApi';
import { fetchTeams } from '../../services/api/teamsApi';
import { fetchMatches } from '../../services/api/matchesApi';
import { fetchTournaments } from '../../services/api/tournamentsApi';
import { fetchPlayerMatchHistoryPaged, fetchPlayerStatistics } from '../../services/api/analyticsApi';
import PlayerAnalyticsCharts from '../../components/PlayerAnalyticsCharts';
import '../../styles/statistics.css';
import '../../styles/points-table.css';

function parseScoreRuns(scoreText) {
  if (!scoreText || typeof scoreText !== 'string') return null;
  const match = scoreText.trim().match(/^(\d+)/);
  return match ? Number(match[1]) : null;
}

export default function PlayerStatistics() {
  const { user } = useAuth();
  const [playerId, setPlayerId] = useState(null);
  const [playerName, setPlayerName] = useState('');
  const [stats, setStats] = useState(null);
  const [history, setHistory] = useState([]);
  const [tournaments, setTournaments] = useState([]);
  const [teams, setTeams] = useState([]);
  const [selectedTeamId, setSelectedTeamId] = useState('');
  const [teamMatches, setTeamMatches] = useState([]);
  const [teamLoading, setTeamLoading] = useState(false);

  const [format, setFormat] = useState('');
  const [season, setSeason] = useState('');
  const [tournamentId, setTournamentId] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [historyPage, setHistoryPage] = useState(0);
  const [historyMeta, setHistoryMeta] = useState({ page: 0, totalPages: 0, totalElements: 0 });

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    fetchTournaments({ size: 50 })
      .then((res) => setTournaments(res?.items || []))
      .catch(() => setTournaments([]));

    fetchTeams({ size: 50 })
      .then((res) => {
        const list = res?.items || [];
        setTeams(list);
        if (list.length > 0) setSelectedTeamId(String(list[0].id));
      })
      .catch(() => setTeams([]));
  }, []);

  useEffect(() => {
    let active = true;
    async function resolvePlayer() {
      if (!user?.id) {
        setLoading(false);
        return;
      }
      setLoading(true);
      setError('');
      try {
        const myProfile = await fetchMyPlayerProfileApi();
        if (active) {
          setPlayerId(myProfile?.id || null);
          setPlayerName(myProfile?.fullName || user.fullName || '');
          if (!myProfile?.id) setLoading(false);
        }
      } catch (err) {
        if (active) {
          const status = err?.statusCode || err?.response?.status;
          if (status === 404) {
            setPlayerId(null);
            setPlayerName(user.fullName || '');
          } else {
            setError(err.normalizedMessage || 'Unable to load your player profile.');
          }
          setLoading(false);
        }
      }
    }
    resolvePlayer();
    return () => {
      active = false;
    };
  }, [user?.id, user?.fullName]);

  useEffect(() => {
    setHistoryPage(0);
  }, [format, season, tournamentId, startDate, endDate, playerId]);

  useEffect(() => {
    if (!playerId) return;
    let active = true;
    setLoading(true);
    setError('');
    const params = {
      format: format || undefined,
      season: season.trim() || undefined,
      tournamentId: tournamentId ? Number(tournamentId) : undefined,
      startDate: startDate || undefined,
      endDate: endDate || undefined,
    };
    Promise.all([
      fetchPlayerStatistics(playerId, params),
      fetchPlayerMatchHistoryPaged(playerId, { ...params, page: historyPage, size: 6 }).catch(() => null),
    ])
      .then(([st, histPaged]) => {
        if (!active) return;
        setStats(st);
        setHistory(Array.isArray(histPaged?.items) ? histPaged.items : []);
        setHistoryMeta({
          page: histPaged?.page ?? 0,
          totalPages: histPaged?.totalPages ?? 0,
          totalElements: histPaged?.totalElements ?? 0,
        });
      })
      .catch((err) => {
        if (active) setError(err.normalizedMessage || 'Unable to load player statistics.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [playerId, format, season, tournamentId, startDate, endDate, historyPage]);

  useEffect(() => {
    if (!selectedTeamId) {
      setTeamMatches([]);
      return;
    }
    let active = true;
    setTeamLoading(true);
    fetchMatches({ size: 100 })
      .then((res) => {
        if (!active) return;
        const tid = Number(selectedTeamId);
        const list = (res?.items || []).filter(
          (m) => Number(m.team1Id) === tid || Number(m.team2Id) === tid
        );
        setTeamMatches(list);
      })
      .catch(() => {
        if (active) setTeamMatches([]);
      })
      .finally(() => {
        if (active) setTeamLoading(false);
      });
    return () => {
      active = false;
    };
  }, [selectedTeamId]);

  const selectedTeam = useMemo(
    () => teams.find((t) => String(t.id) === String(selectedTeamId)) || null,
    [teams, selectedTeamId]
  );

  const teamAnalytics = useMemo(() => {
    if (!selectedTeam) return null;
    const completed = teamMatches.filter(
      (m) => String(m.status || '').toUpperCase() === 'COMPLETED'
    );
    let wins = 0;
    let losses = 0;
    let tiesOrNr = 0;
    let runsForTotal = 0;
    let runsForCount = 0;
    let runsAgainstTotal = 0;
    let runsAgainstCount = 0;

    const seasonMap = new Map();

    const recentForm = completed.slice(0, 5).map((m) => {
      const winner = (m.winningTeamName || '').toLowerCase();
      const tName = (selectedTeam.name || '').toLowerCase();
      if (winner && winner === tName) return { id: m.id, code: 'W', title: m.matchTitle };
      if (winner && winner !== tName) return { id: m.id, code: 'L', title: m.matchTitle };
      return { id: m.id, code: 'NR', title: m.matchTitle };
    });

    completed.forEach((m) => {
      const winner = (m.winningTeamName || '').toLowerCase();
      const tName = (selectedTeam.name || '').toLowerCase();
      const isWin = winner && winner === tName;
      const isLoss = winner && winner !== tName;
      if (isWin) wins += 1;
      else if (isLoss) losses += 1;
      else tiesOrNr += 1;

      const isTeam1 = Number(m.team1Id) === Number(selectedTeam.id);
      const forScore = parseScoreRuns(isTeam1 ? m.team1Score : m.team2Score);
      const againstScore = parseScoreRuns(isTeam1 ? m.team2Score : m.team1Score);
      if (forScore !== null) {
        runsForTotal += forScore;
        runsForCount += 1;
      }
      if (againstScore !== null) {
        runsAgainstTotal += againstScore;
        runsAgainstCount += 1;
      }

      const year = m.matchDate ? String(m.matchDate).slice(0, 4) : 'Unknown';
      const entry = seasonMap.get(year) || { season: year, played: 0, wins: 0, losses: 0 };
      entry.played += 1;
      if (isWin) entry.wins += 1;
      else if (isLoss) entry.losses += 1;
      seasonMap.set(year, entry);
    });

    const decided = wins + losses;
    const winPct = decided > 0 ? Math.round((wins / decided) * 100) : null;
    const avgScored = runsForCount > 0 ? (runsForTotal / runsForCount).toFixed(1) : '—';
    const avgConceded = runsAgainstCount > 0 ? (runsAgainstTotal / runsAgainstCount).toFixed(1) : '—';
    const seasonRows = Array.from(seasonMap.values()).sort((a, b) =>
      b.season.localeCompare(a.season)
    );

    return {
      played: completed.length,
      totalFixtures: teamMatches.length,
      wins,
      losses,
      tiesOrNr,
      winPct,
      avgScored,
      avgConceded,
      recentForm,
      seasonRows,
    };
  }, [selectedTeam, teamMatches]);

  const bat = stats?.batting;
  const bowl = stats?.bowling;
  const recentBars = history.slice(0, 6).reverse();
  const maxBarRuns = Math.max(...recentBars.map((m) => m.runsScored || 0), 1);

  const boundaryRuns = (bat?.fours || 0) * 4 + (bat?.sixes || 0) * 6;
  const totalRuns = bat?.totalRuns || 0;
  const boundaryPct = totalRuns > 0 ? Math.min(100, Math.round((boundaryRuns / totalRuns) * 100)) : 0;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '1.5rem' }}>
      {/* Filters */}
      <section className="dash-panel">
        <div className="dash-panel__header">
          <div>
            <h2 className="dash-panel__title">Player Statistics & Analytics</h2>
            <p className="team-card__summary">
              {playerName ? `Showing career metrics for ${playerName}` : 'Filter statistics by format, season, or tournament.'}
            </p>
          </div>
          <Link to="/compare" className="btn btn-secondary">
            Compare Players
          </Link>
        </div>

        <div
          className="teams-filter-grid"
          style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))' }}
        >
          <select
            value={format}
            onChange={(e) => setFormat(e.target.value)}
            aria-label="Filter statistics by format"
            className="teams-filter-select"
          >
            <option value="">All Formats</option>
            <option value="T20">T20</option>
            <option value="ODI">ODI</option>
            <option value="Test">Test</option>
          </select>

          <input
            type="text"
            value={season}
            onChange={(e) => setSeason(e.target.value)}
            placeholder="Season (e.g. 2026)"
            aria-label="Filter statistics by season"
            className="teams-filter-select"
          />

          <select
            value={tournamentId}
            onChange={(e) => setTournamentId(e.target.value)}
            aria-label="Filter statistics by tournament"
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
            type="date"
            value={startDate}
            onChange={(e) => setStartDate(e.target.value)}
            aria-label="Filter statistics from start date"
            className="teams-filter-select"
          />

          <input
            type="date"
            value={endDate}
            onChange={(e) => setEndDate(e.target.value)}
            aria-label="Filter statistics to end date"
            className="teams-filter-select"
          />
        </div>
      </section>

      {error && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={18} className="auth-alert__icon" />
          <span>{error}</span>
        </div>
      )}

      {loading ? (
        <LoadingSkeleton count={3} />
      ) : !stats || ((bat?.matchesPlayed ?? 0) === 0 && (bowl?.matchesPlayed ?? 0) === 0) ? (
        <EmptyState
          icon={Trophy}
          title="No match statistics recorded yet"
          reason="Your batting and bowling statistics will appear automatically once your first match is scored for these filters."
          primaryAction={{ label: 'Explore Matches', to: '/matches' }}
          secondaryAction={{ label: 'Complete My Profile', to: '/dashboard/profile/edit' }}
        />
      ) : (
        <>
          <section className="stats-kpi-grid" aria-label="Core Cricket Statistics">
            <StatCard
              label="Matches"
              value={bat?.matchesPlayed ?? 0}
              note={`Innings: ${bat?.inningsPlayed ?? 0}`}
              icon={Trophy}
            />
            <StatCard
              label="Total Runs"
              value={bat?.totalRuns ?? 0}
              note={`Best: ${bat?.highestScore ?? '0'}`}
              icon={Flame}
            />
            <StatCard
              label="Batting Average"
              value={bat?.battingAverage ?? 0}
              note={`SR: ${bat?.strikeRate ?? 0}`}
              icon={Target}
            />
            <StatCard
              label="Wickets"
              value={bowl?.wickets ?? 0}
              note={`Econ: ${bowl?.economyRate ?? 0}`}
              icon={Award}
            />
          </section>

          {/* Complete Batting & Bowling Breakdown */}
          <div className="charts-grid charts-grid--equal">
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h3 className="dash-panel__title">Batting Career Breakdown</h3>
                <span className="dash-badge">HS {bat?.highestScore ?? '0'}</span>
              </div>
              <div className="points-table-wrap">
                <table className="points-table">
                  <tbody>
                    <tr><td>Matches / Innings</td><td className="num">{bat?.matchesPlayed ?? 0} / {bat?.inningsPlayed ?? 0}</td></tr>
                    <tr><td>Runs</td><td className="num points-total">{bat?.totalRuns ?? 0}</td></tr>
                    <tr><td>Average</td><td className="num">{bat?.battingAverage ?? 0}</td></tr>
                    <tr><td>Strike Rate</td><td className="num">{bat?.strikeRate ?? 0}</td></tr>
                    <tr><td>Hundreds (100s)</td><td className="num">{bat?.centuries ?? 0}</td></tr>
                    <tr><td>Fifties (50s)</td><td className="num">{bat?.halfCenturies ?? 0}</td></tr>
                    <tr><td>Highest Score</td><td className="num">{bat?.highestScore ?? '0'}</td></tr>
                    <tr><td>Fours / Sixes</td><td className="num">{bat?.fours ?? 0} / {bat?.sixes ?? 0}</td></tr>
                  </tbody>
                </table>
              </div>
            </section>

            <section className="dash-panel">
              <div className="dash-panel__header">
                <h3 className="dash-panel__title">Bowling Career Breakdown</h3>
                <span className="dash-badge dash-badge--neutral">Best {bowl?.bestBowlingFigures || '—'}</span>
              </div>
              <div className="points-table-wrap">
                <table className="points-table">
                  <tbody>
                    <tr><td>Overs</td><td className="num">{bowl?.oversBowled ?? '0.0'}</td></tr>
                    <tr><td>Wickets</td><td className="num points-total">{bowl?.wickets ?? 0}</td></tr>
                    <tr><td>Economy</td><td className="num">{bowl?.economyRate ?? 0}</td></tr>
                    <tr><td>Average</td><td className="num">{bowl?.bowlingAverage ?? 0}</td></tr>
                    <tr><td>Strike Rate</td><td className="num">{bowl?.bowlingStrikeRate ?? 0}</td></tr>
                    <tr><td>Best Bowling</td><td className="num">{bowl?.bestBowlingFigures || '—'}</td></tr>
                    <tr><td>Maidens</td><td className="num">{bowl?.maidens ?? 0}</td></tr>
                    <tr><td>Wides / No-Balls</td><td className="num">{bowl?.wides ?? 0} / {bowl?.noBalls ?? 0}</td></tr>
                    <tr><td>5-Wicket Hauls</td><td className="num">{bowl?.fiveWicketHauls ?? 0}</td></tr>
                  </tbody>
                </table>
              </div>
            </section>
          </div>

          {/* Visual Charts */}
          <div className="charts-grid">
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h3 className="dash-panel__title">Recent Innings Runs Trend</h3>
                <BarChart3 size={18} style={{ color: 'var(--accent-secondary)' }} />
              </div>
              {recentBars.length === 0 ? (
                <p className="team-card__summary">No completed innings yet for this filter.</p>
              ) : (
                <div className="bar-chart" role="img" aria-label="Recent innings runs bar chart">
                  {recentBars.map((m, idx) => {
                    const heightPct = Math.max(8, Math.round(((m.runsScored || 0) / maxBarRuns) * 100));
                    return (
                      <div key={`${m.matchId}-${idx}`} className="bar-chart__col" title={`${m.matchTitle}: ${m.runsScored} runs`}>
                        <span className="bar-chart__value">{m.runsScored ?? 0}</span>
                        <div className="bar-chart__track">
                          <div className="bar-chart__fill" style={{ height: `${heightPct}%` }} />
                        </div>
                        <span className="bar-chart__label">{m.matchDate || `M${idx + 1}`}</span>
                      </div>
                    );
                  })}
                </div>
              )}
            </section>

            <section className="dash-panel">
              <div className="dash-panel__header">
                <h3 className="dash-panel__title">Scoring & Impact Profile</h3>
                <TrendingUp size={18} style={{ color: 'var(--accent-secondary)' }} />
              </div>
              <div className="metric-bars">
                <div className="metric-bar-item">
                  <div className="metric-bar-item__row">
                    <span className="metric-bar-item__label">Boundary Run Share</span>
                    <span className="metric-bar-item__value">{boundaryPct}% ({boundaryRuns} / {totalRuns})</span>
                  </div>
                  <div className="completion-bar">
                    <div className="completion-bar__fill" style={{ width: `${boundaryPct}%` }} />
                  </div>
                </div>

                <div className="metric-bar-item">
                  <div className="metric-bar-item__row">
                    <span className="metric-bar-item__label">Not Out Rate</span>
                    <span className="metric-bar-item__value">
                      {bat?.inningsPlayed > 0
                        ? `${Math.round(((bat?.notOuts || 0) / bat.inningsPlayed) * 100)}%`
                        : '0%'}
                    </span>
                  </div>
                  <div className="completion-bar">
                    <div
                      className="completion-bar__fill"
                      style={{
                        width: `${
                          bat?.inningsPlayed > 0
                            ? Math.min(100, Math.round(((bat?.notOuts || 0) / bat.inningsPlayed) * 100))
                            : 0
                        }%`,
                      }}
                    />
                  </div>
                </div>
              </div>
            </section>
          </div>

          <PlayerAnalyticsCharts
            history={history}
            formatBreakdown={stats?.formatBreakdown || []}
          />

          <section className="dash-panel">
            <div className="dash-panel__header">
              <h3 className="dash-panel__title">Fielding Contributions</h3>
              <span className="dash-badge dash-badge--neutral">
                {stats?.fielding?.available ? 'Tracked' : 'Unavailable'}
              </span>
            </div>
            <p className="team-card__summary">
              {stats?.fielding?.note ||
                'Individual fielder attribution (catches, run-outs, stumpings) is not recorded on delivery records in the current schema.'}
            </p>
          </section>

          <section className="dash-panel">
            <div className="dash-panel__header">
              <h2 className="dash-panel__title">Recent Match Performances ({historyMeta.totalElements})</h2>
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
            {history.length === 0 ? (
              <p className="team-card__summary">No completed innings yet.</p>
            ) : (
              <div className="request-list">
                {history.map((m, idx) => (
                  <div key={`${m.matchId}-${idx}`} className="request-row">
                    <div className="request-row__info">
                      <span className="request-row__title">{m.matchTitle}</span>
                      <span className="request-row__meta">
                        {m.format} &bull; {m.matchDate}
                        {m.opponentName ? ` • vs ${m.opponentName}` : ''}
                        {m.tournamentName ? ` • ${m.tournamentName}` : ''}
                        {m.dismissalText ? ` • ${m.dismissalText}` : ''}
                      </span>
                    </div>
                    <div className="request-row__actions">
                      <span className="dash-badge">
                        <Activity size={12} /> Bat: {m.runsScored}({m.ballsFaced}){m.out ? '' : '*'}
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

      {/* Team Analytics Section */}
      <section className="dash-panel" aria-label="Team Analytics">
        <div className="dash-panel__header">
          <div>
            <h2 className="dash-panel__title">Team Analytics</h2>
            <p className="team-card__summary">
              Win-loss record, recent form, and season comparison from completed team fixtures.
            </p>
          </div>
          <select
            value={selectedTeamId}
            onChange={(e) => setSelectedTeamId(e.target.value)}
            aria-label="Select team for analytics"
            className="teams-filter-select"
            style={{ maxWidth: '240px' }}
          >
            {teams.length === 0 && <option value="">No teams available</option>}
            {teams.map((t) => (
              <option key={t.id} value={t.id}>
                {t.name}
              </option>
            ))}
          </select>
        </div>

        {teamLoading ? (
          <LoadingSkeleton count={2} />
        ) : !teamAnalytics || teamAnalytics.totalFixtures === 0 ? (
          <EmptyState
            icon={Shield}
            title="No team matches found"
            reason="Team analytics will populate once this team has scheduled or completed matches."
            primaryAction={{ label: 'View Teams', to: '/teams' }}
          />
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
            <div className="stats-kpi-grid">
              <StatCard
                label="Matches Played"
                value={teamAnalytics.played}
                note={`Scheduled: ${teamAnalytics.totalFixtures}`}
                icon={Trophy}
              />
              <StatCard
                label="Wins / Losses"
                value={`${teamAnalytics.wins}W - ${teamAnalytics.losses}L`}
                note={`NR/Tie: ${teamAnalytics.tiesOrNr}`}
                icon={Award}
              />
              <StatCard
                label="Win Percentage"
                value={teamAnalytics.winPct !== null ? `${teamAnalytics.winPct}%` : '—'}
                note="Decided matches"
                icon={TrendingUp}
              />
              <StatCard
                label="Batting / Bowling Avg"
                value={`${teamAnalytics.avgScored} / ${teamAnalytics.avgConceded}`}
                note="Avg runs scored vs conceded"
                icon={Activity}
              />
            </div>

            <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', gap: '0.6rem' }}>
              <span className="team-card__summary" style={{ fontWeight: 600 }}>Recent Form:</span>
              {teamAnalytics.recentForm.length === 0 ? (
                <span className="team-card__summary">No completed matches yet</span>
              ) : (
                teamAnalytics.recentForm.map((f) => (
                  <Link
                    key={f.id}
                    to={`/matches/${f.id}`}
                    title={f.title}
                    className={`dash-badge ${f.code === 'W' ? '' : 'dash-badge--neutral'}`}
                  >
                    {f.code}
                  </Link>
                ))
              )}
            </div>

            {teamAnalytics.seasonRows.length > 0 && (
              <div className="points-table-wrap">
                <table className="points-table">
                  <thead>
                    <tr>
                      <th>Season</th>
                      <th className="num">Played</th>
                      <th className="num">Wins</th>
                      <th className="num">Losses</th>
                      <th className="num">Win %</th>
                    </tr>
                  </thead>
                  <tbody>
                    {teamAnalytics.seasonRows.map((row) => {
                      const pct =
                        row.wins + row.losses > 0
                          ? `${Math.round((row.wins / (row.wins + row.losses)) * 100)}%`
                          : '—';
                      return (
                        <tr key={row.season}>
                          <td className="batter-name">{row.season}</td>
                          <td className="num">{row.played}</td>
                          <td className="num">{row.wins}</td>
                          <td className="num">{row.losses}</td>
                          <td className="num points-total">{pct}</td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        )}
      </section>
    </div>
  );
}
