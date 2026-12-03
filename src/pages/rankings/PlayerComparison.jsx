import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { AlertCircle, GitCompare, Search } from 'lucide-react';
import SectionTitle from '../../components/SectionTitle';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { fetchPlayers } from '../../services/api/playersApi';
import { comparePlayersApi } from '../../services/api/rankingsApi';
import { fetchTournaments } from '../../services/api/tournamentsApi';
import '../../styles/statistics.css';
import '../../styles/points-table.css';

export default function PlayerComparison() {
  const [searchParams] = useSearchParams();
  const [playerPool, setPlayerPool] = useState([]);
  const [searchTerm, setSearchTerm] = useState('');
  const [selectedIds, setSelectedIds] = useState(() => {
    const raw = searchParams.get('players');
    if (!raw) return [];
    return raw
      .split(',')
      .map((s) => Number(s.trim()))
      .filter((n) => Number.isFinite(n) && n > 0)
      .slice(0, 4);
  });
  const [format, setFormat] = useState('');
  const [season, setSeason] = useState('');
  const [tournamentId, setTournamentId] = useState('');
  const [tournaments, setTournaments] = useState([]);

  const [comparison, setComparison] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    fetchTournaments({ size: 50 })
      .then((res) => setTournaments(res?.items || []))
      .catch(() => setTournaments([]));
  }, []);

  useEffect(() => {
    fetchPlayers({ search: searchTerm.trim() || undefined, size: 20 })
      .then((res) => setPlayerPool(res?.items || []))
      .catch(() => setPlayerPool([]));
  }, [searchTerm]);

  useEffect(() => {
    if (selectedIds.length < 2) {
      setComparison(null);
      return;
    }

    let active = true;
    setLoading(true);
    setError('');
    comparePlayersApi(selectedIds, {
      format: format || undefined,
      season: season.trim() || undefined,
      tournamentId: tournamentId ? Number(tournamentId) : undefined,
    })
      .then((data) => {
        if (active) setComparison(data);
      })
      .catch((err) => {
        if (active) setError(err.normalizedMessage || 'Unable to compare players.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [selectedIds, format, season, tournamentId]);

  const togglePlayer = (id) => {
    setSelectedIds((prev) => {
      if (prev.includes(id)) return prev.filter((item) => item !== id);
      if (prev.length >= 4) return prev;
      return [...prev, id];
    });
  };

  const compared = comparison?.players || [];

  return (
    <>
      <section className="page-header">
        <div className="container">
          <SectionTitle
            eyebrow="Head-to-Head Analytics"
            title="Player Comparison"
            subtitle="Select 2 to 4 players to compare batting, bowling, and format-wise statistics side by side."
          />
        </div>
      </section>

      <section className="section">
        <div className="container" style={{ display: 'flex', flexDirection: 'column', gap: '1.5rem' }}>
          {/* Selector Toolbar */}
          <div className="teams-toolbar" style={{ marginBottom: 0 }}>
            <div className="teams-filter-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))' }}>
              <div className="teams-search-wrap">
                <Search size={17} className="teams-search-icon" aria-hidden="true" />
                <input
                  type="search"
                  value={searchTerm}
                  onChange={(e) => setSearchTerm(e.target.value)}
                  placeholder="Search players to add (min 2, max 4)..."
                  aria-label="Search players to compare"
                  className="teams-search-input"
                />
              </div>

              <select
                value={format}
                onChange={(e) => setFormat(e.target.value)}
                aria-label="Comparison format scope"
                className="teams-filter-select"
              >
                <option value="">Overall Scope</option>
                <option value="T20">T20 Only</option>
                <option value="ODI">ODI Only</option>
                <option value="Test">Test Only</option>
              </select>

              <input
                type="text"
                value={season}
                onChange={(e) => setSeason(e.target.value)}
                placeholder="Season (e.g. 2026)"
                aria-label="Comparison season scope"
                className="teams-filter-select"
              />

              <select
                value={tournamentId}
                onChange={(e) => setTournamentId(e.target.value)}
                aria-label="Comparison tournament scope"
                className="teams-filter-select"
              >
                <option value="">All Tournaments</option>
                {tournaments.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.name}
                  </option>
                ))}
              </select>

              <span className="dash-badge">{selectedIds.length} / 4 Selected</span>
            </div>

            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.5rem' }}>
              {playerPool.map((p) => {
                const isSelected = selectedIds.includes(p.id);
                return (
                  <button
                    key={p.id}
                    type="button"
                    onClick={() => togglePlayer(p.id)}
                    className={`match-cat-btn ${isSelected ? 'match-cat-btn--active' : ''}`}
                  >
                    {p.fullName} ({p.playingRole})
                  </button>
                );
              })}
            </div>
          </div>

          {error && (
            <div className="auth-alert auth-alert--error" role="alert">
              <AlertCircle size={18} className="auth-alert__icon" />
              <span>{error}</span>
            </div>
          )}

          {loading ? (
            <LoadingSkeleton count={3} />
          ) : compared.length < 2 ? (
            <div className="empty-state">
              <div className="empty-state__icon">
                <GitCompare size={26} />
              </div>
              <h2 className="empty-state__title">Select at least 2 players</h2>
              <p className="empty-state__desc">
                Choose two or more players above to compare their career batting, bowling, and
                format breakdown.
              </p>
            </div>
          ) : (
            <>
              {/* Comparison Table */}
              <section className="dash-panel">
                <div className="dash-panel__header">
                  <h2 className="dash-panel__title">
                    Comparison Matrix ({comparison.formatScope})
                  </h2>
                </div>

                <div className="points-table-wrap">
                  <table className="points-table">
                    <thead>
                      <tr>
                        <th>Metric</th>
                        {compared.map((c) => (
                          <th key={c.player.id} className="num">
                            <Link to={`/players/${c.player.id}`} className="auth-link">
                              {c.player.fullName}
                            </Link>
                          </th>
                        ))}
                      </tr>
                    </thead>
                    <tbody>
                      {[
                        { label: 'Matches', get: (c) => c.batting.matchesPlayed },
                        { label: 'Innings', get: (c) => c.batting.inningsPlayed },
                        { label: 'Runs', get: (c) => c.batting.totalRuns },
                        { label: 'Batting Average', get: (c) => c.batting.battingAverage },
                        { label: 'Strike Rate', get: (c) => c.batting.strikeRate },
                        { label: 'Highest Score', get: (c) => c.batting.highestScore },
                        { label: '50s / 100s', get: (c) => `${c.batting.halfCenturies} / ${c.batting.centuries}` },
                        { label: '4s / 6s', get: (c) => `${c.batting.fours} / ${c.batting.sixes}` },
                        { label: 'Wickets', get: (c) => c.bowling.wickets },
                        { label: 'Overs Bowled', get: (c) => c.bowling.oversBowled },
                        { label: 'Bowling Economy', get: (c) => c.bowling.economyRate },
                        { label: 'Bowling Average', get: (c) => c.bowling.bowlingAverage },
                        { label: 'Bowling Strike Rate', get: (c) => c.bowling.bowlingStrikeRate },
                        { label: 'Maidens', get: (c) => c.bowling.maidens },
                        { label: '5W Hauls', get: (c) => c.bowling.fiveWicketHauls },
                        { label: 'Best Bowling', get: (c) => c.bowling.bestBowlingFigures || '—' },
                      ].map((row) => (
                        <tr key={row.label}>
                          <td className="batter-name">{row.label}</td>
                          {compared.map((c) => (
                            <td key={`${row.label}-${c.player.id}`} className="num">
                              {row.get(c)}
                            </td>
                          ))}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </section>

              {/* Visual Bar Comparison */}
              <div className="charts-grid">
                <section className="dash-panel">
                  <h3 className="dash-panel__title">Runs Comparison</h3>
                  <div className="metric-bars">
                    {compared.map((c) => {
                      const maxRuns = Math.max(...compared.map((x) => x.batting.totalRuns), 1);
                      const pct = Math.round((c.batting.totalRuns / maxRuns) * 100);
                      return (
                        <div key={c.player.id} className="metric-bar-item">
                          <div className="metric-bar-item__row">
                            <span className="metric-bar-item__label">{c.player.fullName}</span>
                            <span className="metric-bar-item__value">{c.batting.totalRuns} runs</span>
                          </div>
                          <div className="completion-bar">
                            <div className="completion-bar__fill" style={{ width: `${pct}%` }} />
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </section>

                <section className="dash-panel">
                  <h3 className="dash-panel__title">Wickets Comparison</h3>
                  <div className="metric-bars">
                    {compared.map((c) => {
                      const maxWkts = Math.max(...compared.map((x) => x.bowling.wickets), 1);
                      const pct = Math.round((c.bowling.wickets / maxWkts) * 100);
                      return (
                        <div key={c.player.id} className="metric-bar-item">
                          <div className="metric-bar-item__row">
                            <span className="metric-bar-item__label">{c.player.fullName}</span>
                            <span className="metric-bar-item__value">{c.bowling.wickets} wkts</span>
                          </div>
                          <div className="completion-bar">
                            <div className="completion-bar__fill" style={{ width: `${pct}%` }} />
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </section>

                <section className="dash-panel">
                  <h3 className="dash-panel__title">Batting Average Comparison</h3>
                  <div className="metric-bars">
                    {compared.map((c) => {
                      const maxAvg = Math.max(...compared.map((x) => x.batting.battingAverage || 0), 1);
                      const pct = Math.round(((c.batting.battingAverage || 0) / maxAvg) * 100);
                      return (
                        <div key={`avg-${c.player.id}`} className="metric-bar-item">
                          <div className="metric-bar-item__row">
                            <span className="metric-bar-item__label">{c.player.fullName}</span>
                            <span className="metric-bar-item__value">{c.batting.battingAverage ?? 0}</span>
                          </div>
                          <div className="completion-bar">
                            <div className="completion-bar__fill" style={{ width: `${pct}%` }} />
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </section>

                <section className="dash-panel">
                  <h3 className="dash-panel__title">Strike Rate Comparison</h3>
                  <div className="metric-bars">
                    {compared.map((c) => {
                      const maxSr = Math.max(...compared.map((x) => x.batting.strikeRate || 0), 1);
                      const pct = Math.round(((c.batting.strikeRate || 0) / maxSr) * 100);
                      return (
                        <div key={`sr-${c.player.id}`} className="metric-bar-item">
                          <div className="metric-bar-item__row">
                            <span className="metric-bar-item__label">{c.player.fullName}</span>
                            <span className="metric-bar-item__value">{c.batting.strikeRate ?? 0}</span>
                          </div>
                          <div className="completion-bar">
                            <div className="completion-bar__fill" style={{ width: `${pct}%` }} />
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </section>
              </div>
            </>
          )}
        </div>
      </section>
    </>
  );
}
