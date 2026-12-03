import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertCircle,
  Award,
  BarChart3,
  ChevronLeft,
  ChevronRight,
  GitCompare,
  Info,
  Trophy,
} from 'lucide-react';
import SectionTitle from '../../components/SectionTitle';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { getInitials } from '../../utils/cricketConstants';
import {
  fetchAllRounderRankings,
  fetchBattingRankings,
  fetchBowlingRankings,
  fetchTopPerformers,
} from '../../services/api/rankingsApi';
import { fetchTournaments } from '../../services/api/tournamentsApi';
import '../../styles/home.css';
import '../../styles/statistics.css';
import '../../styles/points-table.css';
import '../../styles/responsive.css';

const TABS = [
  { id: 'batting', label: 'Batting Rankings' },
  { id: 'bowling', label: 'Bowling Rankings' },
  { id: 'allRounders', label: 'All-Rounders' },
  { id: 'topPerformers', label: 'Top Performers' },
];

const FORMATS = ['', 'T20', 'ODI', 'Test'];

const BATTING_SORTS = [
  { value: 'runs', label: 'Most Runs' },
  { value: 'average', label: 'Highest Average' },
  { value: 'strikeRate', label: 'Highest Strike Rate' },
  { value: 'centuries', label: 'Most Centuries' },
  { value: 'halfCenturies', label: 'Most 50s' },
  { value: 'fours', label: 'Most Fours' },
  { value: 'sixes', label: 'Most Sixes' },
];

const BOWLING_SORTS = [
  { value: 'wickets', label: 'Most Wickets' },
  { value: 'average', label: 'Best Average' },
  { value: 'economy', label: 'Best Economy' },
  { value: 'strikeRate', label: 'Best Strike Rate' },
  { value: 'fiveWicketHauls', label: 'Most 5W Hauls' },
];

export default function Rankings() {
  const [activeTab, setActiveTab] = useState('batting');
  const [format, setFormat] = useState('');
  const [season, setSeason] = useState('');
  const [country, setCountry] = useState('');
  const [tournamentId, setTournamentId] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [qualifiedOnly, setQualifiedOnly] = useState(true);
  const [tournaments, setTournaments] = useState([]);
  const [sortBy, setSortBy] = useState('runs');
  const [page, setPage] = useState(0);

  const [leaderboard, setLeaderboard] = useState(null);
  const [topPerformers, setTopPerformers] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    fetchTournaments({ size: 50 })
      .then((res) => setTournaments(res?.items || []))
      .catch(() => setTournaments([]));
  }, []);

  useEffect(() => {
    setPage(0);
    if (activeTab === 'batting') setSortBy('runs');
    if (activeTab === 'bowling') setSortBy('wickets');
  }, [activeTab]);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');

    const params = {
      format: format || undefined,
      season: season.trim() || undefined,
      country: country.trim() || undefined,
      tournamentId: tournamentId ? Number(tournamentId) : undefined,
      startDate: startDate || undefined,
      endDate: endDate || undefined,
      qualifiedOnly,
      sortBy,
      page,
      size: 10,
    };

    const request =
      activeTab === 'batting'
        ? fetchBattingRankings(params)
        : activeTab === 'bowling'
          ? fetchBowlingRankings(params)
          : activeTab === 'allRounders'
            ? fetchAllRounderRankings(params)
            : fetchTopPerformers({
                format: format || undefined,
                season: season.trim() || undefined,
                tournamentId: tournamentId ? Number(tournamentId) : undefined,
              });

    request
      .then((res) => {
        if (!active) return;
        if (activeTab === 'topPerformers') {
          setTopPerformers(res);
          setLeaderboard(null);
        } else {
          setLeaderboard(res);
          setTopPerformers(null);
        }
      })
      .catch((err) => {
        if (active) {
          setError(err.normalizedMessage || 'Unable to load rankings from backend.');
          setLeaderboard(null);
          setTopPerformers(null);
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [activeTab, format, season, country, tournamentId, startDate, endDate, qualifiedOnly, sortBy, page]);

  const items = leaderboard?.items || [];

  return (
    <>
      <section className="page-header">
        <div className="container">
          <SectionTitle
            eyebrow="Official Standings & Leaderboards"
            title="CricketHub Rankings"
            subtitle="Format-based batting, bowling, and all-rounder leaderboards calculated from completed matches."
            action={
              <Link to="/compare" className="btn btn-primary btn-lg">
                <GitCompare size={18} /> Compare Players
              </Link>
            }
          />
        </div>
      </section>

      <section className="section">
        <div className="container" style={{ display: 'flex', flexDirection: 'column', gap: '1.5rem' }}>
          {/* Category Tabs */}
          <div className="matches-category-tabs" role="tablist">
            {TABS.map((t) => (
              <button
                key={t.id}
                type="button"
                role="tab"
                aria-selected={activeTab === t.id}
                onClick={() => setActiveTab(t.id)}
                className={`match-cat-btn ${
                  activeTab === t.id ? 'match-cat-btn--active' : ''
                }`}
              >
                {t.label}
              </button>
            ))}
          </div>

          {/* Filters */}
          <div className="teams-toolbar" style={{ marginBottom: 0 }}>
            <div className="teams-filter-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))' }}>
              <select
                value={format}
                onChange={(e) => {
                  setFormat(e.target.value);
                  setPage(0);
                }}
                aria-label="Filter by format"
                className="teams-filter-select"
              >
                {FORMATS.map((f) => (
                  <option key={f || 'overall'} value={f}>
                    {f || 'Overall (All Formats)'}
                  </option>
                ))}
              </select>

              <input
                type="text"
                value={season}
                onChange={(e) => {
                  setSeason(e.target.value);
                  setPage(0);
                }}
                placeholder="Season (e.g. 2026)"
                aria-label="Filter by season"
                className="teams-filter-select"
              />

              <select
                value={tournamentId}
                onChange={(e) => {
                  setTournamentId(e.target.value);
                  setPage(0);
                }}
                aria-label="Filter by tournament"
                className="teams-filter-select"
              >
                <option value="">All Tournaments</option>
                {tournaments.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.name}
                  </option>
                ))}
              </select>

              {activeTab !== 'topPerformers' && (
                <>
                  <input
                    type="text"
                    value={country}
                    onChange={(e) => {
                      setCountry(e.target.value);
                      setPage(0);
                    }}
                    placeholder="Country / Nationality"
                    aria-label="Filter by country"
                    className="teams-filter-select"
                  />
                  <input
                    type="date"
                    value={startDate}
                    onChange={(e) => {
                      setStartDate(e.target.value);
                      setPage(0);
                    }}
                    aria-label="Filter from date"
                    className="teams-filter-select"
                  />
                  <input
                    type="date"
                    value={endDate}
                    onChange={(e) => {
                      setEndDate(e.target.value);
                      setPage(0);
                    }}
                    aria-label="Filter to date"
                    className="teams-filter-select"
                  />
                  <label
                    className="teams-filter-select"
                    style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', cursor: 'pointer' }}
                  >
                    <input
                      type="checkbox"
                      checked={qualifiedOnly}
                      onChange={(e) => {
                        setQualifiedOnly(e.target.checked);
                        setPage(0);
                      }}
                    />
                    <span>Qualified Only</span>
                  </label>
                </>
              )}

              {(activeTab === 'batting' || activeTab === 'bowling') && (
                <select
                  value={sortBy}
                  onChange={(e) => {
                    setSortBy(e.target.value);
                    setPage(0);
                  }}
                  aria-label="Sort leaderboard by"
                  className="teams-filter-select"
                >
                  {(activeTab === 'batting' ? BATTING_SORTS : BOWLING_SORTS).map((s) => (
                    <option key={s.value} value={s.value}>
                      Sort: {s.label}
                    </option>
                  ))}
                </select>
              )}
            </div>
          </div>

          {/* Qualification & Methodology */}
          {leaderboard && (
            <div className="auth-alert auth-alert--info" role="note" style={{ marginBottom: 0 }}>
              <Info size={18} className="auth-alert__icon" />
              <div>
                <strong>Qualification:</strong> {leaderboard.qualificationRule}{' '}
                <span>{leaderboard.methodology}</span>
              </div>
            </div>
          )}

          {error && (
            <div className="auth-alert auth-alert--error" role="alert">
              <AlertCircle size={18} className="auth-alert__icon" />
              <span>{error}</span>
            </div>
          )}

          {loading ? (
            <LoadingSkeleton count={4} />
          ) : activeTab === 'topPerformers' ? (
            !topPerformers ? (
              <div className="empty-state">
                <Trophy size={26} />
                <h2 className="empty-state__title">No Top Performers Data</h2>
                <p className="empty-state__desc">Complete matches in the backend to populate top performers.</p>
              </div>
            ) : (
              <div className="cards-grid">
                {[
                  { title: 'Top Batters (Runs)', list: topPerformers.topBatters, val: (r) => `${r.runs} runs` },
                  { title: 'Top Bowlers (Wickets)', list: topPerformers.topBowlers, val: (r) => `${r.wickets} wkts` },
                  { title: 'Best All-Rounders', list: topPerformers.bestAllRounders, val: (r) => `${r.combinedRating} pts` },
                  { title: 'Highest Individual Scores', list: topPerformers.highestIndividualScores, val: (r) => r.highestScore },
                  { title: 'Best Bowling Figures', list: topPerformers.bestBowlingPerformances, val: (r) => r.bestFigures },
                  { title: 'Most Sixes', list: topPerformers.mostSixes, val: (r) => `${r.sixes} sixes` },
                ].map((section) => (
                  <section key={section.title} className="dash-panel">
                    <div className="dash-panel__header">
                      <h2 className="dash-panel__title">{section.title}</h2>
                      <Award size={18} style={{ color: 'var(--accent-secondary)' }} />
                    </div>
                    {(section.list || []).length === 0 ? (
                      <p className="team-card__summary">No completed match records yet.</p>
                    ) : (
                      <div className="activity-list">
                        {section.list.map((p) => (
                          <Link key={p.playerId} to={`/players/${p.playerId}`} className="activity-item">
                            <span className="points-team-badge team-card__crest--emerald">
                              {getInitials(p.playerName)}
                            </span>
                            <div>
                              <p className="activity-item__title">{p.playerName}</p>
                              <p className="activity-item__meta">{p.teamName || p.nationality || 'CricketHub'}</p>
                            </div>
                            <span className="activity-item__time dash-badge">{section.val(p)}</span>
                          </Link>
                        ))}
                      </div>
                    )}
                  </section>
                ))}
              </div>
            )
          ) : items.length === 0 ? (
            <div className="empty-state">
              <div className="empty-state__icon">
                <BarChart3 size={26} />
              </div>
              <h2 className="empty-state__title">No Qualified Players Yet</h2>
              <p className="empty-state__desc">
                No completed match statistics meet the current filters or qualification criteria.
              </p>
            </div>
          ) : (
            <section className="dash-panel">
              {/* Top 5 Leaders Visual Chart */}
              {items.length > 0 && (
                <div style={{ marginBottom: '1.25rem' }}>
                  <h2 className="dash-panel__title" style={{ marginBottom: '0.75rem' }}>
                    Top {Math.min(5, items.length)} Leaders
                  </h2>
                  <div className="metric-bars">
                    {(() => {
                      const top5 = items.slice(0, 5);
                      const getMetric = (r) =>
                        activeTab === 'batting'
                          ? r.runs || 0
                          : activeTab === 'bowling'
                            ? r.wickets || 0
                            : r.combinedRating || 0;
                      const maxVal = Math.max(...top5.map(getMetric), 1);
                      return top5.map((r) => {
                        const val = getMetric(r);
                        const pct = Math.max(4, Math.round((val / maxVal) * 100));
                        const unit =
                          activeTab === 'batting'
                            ? 'runs'
                            : activeTab === 'bowling'
                              ? 'wkts'
                              : 'pts';
                        return (
                          <div key={`bar-${r.playerId}`} className="metric-bar-item">
                            <div className="metric-bar-item__row">
                              <span className="metric-bar-item__label">
                                #{r.rank} {r.playerName}
                              </span>
                              <span className="metric-bar-item__value">
                                {val} {unit}
                              </span>
                            </div>
                            <div className="completion-bar">
                              <div className="completion-bar__fill" style={{ width: `${pct}%` }} />
                            </div>
                          </div>
                        );
                      });
                    })()}
                  </div>
                </div>
              )}

              {/* Desktop Table */}
              <div className="points-table-wrap desktop-table-only">
                <table className="points-table">
                  <thead>
                    {activeTab === 'batting' && (
                      <tr>
                        <th>Rank</th>
                        <th>Player</th>
                        <th className="num">M</th>
                        <th className="num">Inn</th>
                        <th className="num">Runs</th>
                        <th className="num">Avg</th>
                        <th className="num">SR</th>
                        <th className="num">HS</th>
                        <th className="num">50/100</th>
                        <th className="num">4s/6s</th>
                      </tr>
                    )}
                    {activeTab === 'bowling' && (
                      <tr>
                        <th>Rank</th>
                        <th>Player</th>
                        <th className="num">M</th>
                        <th className="num">Overs</th>
                        <th className="num">Wkts</th>
                        <th className="num">Runs</th>
                        <th className="num">Avg</th>
                        <th className="num">Econ</th>
                        <th className="num">SR</th>
                        <th className="num">Best</th>
                      </tr>
                    )}
                    {activeTab === 'allRounders' && (
                      <tr>
                        <th>Rank</th>
                        <th>Player</th>
                        <th className="num">M</th>
                        <th className="num">Runs</th>
                        <th className="num">Wkts</th>
                        <th className="num">Bat Avg</th>
                        <th className="num">Bowl Econ</th>
                        <th className="num">Rating</th>
                      </tr>
                    )}
                  </thead>
                  <tbody>
                    {items.map((r) => (
                      <tr key={r.playerId}>
                        <td className="points-pos">#{r.rank}</td>
                        <td>
                          <Link to={`/players/${r.playerId}`} className="points-team-cell">
                            <span className="points-team-badge team-card__crest--emerald">
                              {getInitials(r.playerName)}
                            </span>
                            <span>{r.playerName}</span>
                          </Link>
                        </td>
                        {activeTab === 'batting' && (
                          <>
                            <td className="num">{r.matches}</td>
                            <td className="num">{r.innings}</td>
                            <td className="num points-total">{r.runs}</td>
                            <td className="num">{r.average}</td>
                            <td className="num">{r.strikeRate}</td>
                            <td className="num">{r.highestScore}</td>
                            <td className="num">{r.halfCenturies}/{r.centuries}</td>
                            <td className="num">{r.fours}/{r.sixes}</td>
                          </>
                        )}
                        {activeTab === 'bowling' && (
                          <>
                            <td className="num">{r.matches}</td>
                            <td className="num">{r.oversBowled}</td>
                            <td className="num points-total">{r.wickets}</td>
                            <td className="num">{r.runsConceded}</td>
                            <td className="num">{r.average}</td>
                            <td className="num">{r.economy}</td>
                            <td className="num">{r.strikeRate}</td>
                            <td className="num">{r.bestFigures}</td>
                          </>
                        )}
                        {activeTab === 'allRounders' && (
                          <>
                            <td className="num">{r.matches}</td>
                            <td className="num">{r.runs}</td>
                            <td className="num">{r.wickets}</td>
                            <td className="num">{r.battingAverage}</td>
                            <td className="num">{r.bowlingEconomy}</td>
                            <td className="num points-total">{r.combinedRating}</td>
                          </>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              {/* Mobile Ranking Cards */}
              <div className="mobile-cards-only">
                {items.map((r) => (
                  <Link key={r.playerId} to={`/players/${r.playerId}`} className="mobile-rank-card">
                    <div className="mobile-rank-card__top">
                      <div className="points-team-cell">
                        <span className="points-pos">#{r.rank}</span>
                        <span>{r.playerName}</span>
                      </div>
                      <span className="dash-badge">
                        {activeTab === 'batting'
                          ? `${r.runs} runs`
                          : activeTab === 'bowling'
                            ? `${r.wickets} wkts`
                            : `${r.combinedRating} pts`}
                      </span>
                    </div>
                    <div
                      style={{
                        display: 'flex',
                        flexWrap: 'wrap',
                        gap: '0.75rem',
                        marginTop: '0.45rem',
                        fontSize: '0.82rem',
                        color: 'var(--text-muted)',
                      }}
                    >
                      {activeTab === 'batting' && (
                        <>
                          <span>M: {r.matches}</span>
                          <span>Avg: {r.average}</span>
                          <span>SR: {r.strikeRate}</span>
                          <span>HS: {r.highestScore}</span>
                        </>
                      )}
                      {activeTab === 'bowling' && (
                        <>
                          <span>M: {r.matches}</span>
                          <span>Overs: {r.oversBowled}</span>
                          <span>Econ: {r.economy}</span>
                          <span>Best: {r.bestFigures}</span>
                        </>
                      )}
                      {activeTab === 'allRounders' && (
                        <>
                          <span>M: {r.matches}</span>
                          <span>Runs: {r.runs}</span>
                          <span>Wkts: {r.wickets}</span>
                          <span>Econ: {r.bowlingEconomy}</span>
                        </>
                      )}
                    </div>
                  </Link>
                ))}
              </div>

              {/* Pagination */}
              {leaderboard.totalPages > 1 && (
                <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '0.6rem', alignItems: 'center' }}>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    disabled={page === 0}
                    onClick={() => setPage((p) => Math.max(0, p - 1))}
                  >
                    <ChevronLeft size={16} /> Prev
                  </button>
                  <span className="team-card__summary">
                    Page {page + 1} of {leaderboard.totalPages}
                  </span>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    disabled={page + 1 >= leaderboard.totalPages}
                    onClick={() => setPage((p) => p + 1)}
                  >
                    Next <ChevronRight size={16} />
                  </button>
                </div>
              )}
            </section>
          )}
        </div>
      </section>
    </>
  );
}
