import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, Plus, RotateCcw, Search, Trophy } from 'lucide-react';
import SectionTitle from '../../components/SectionTitle';
import MatchCard from '../../components/matches/MatchCard';
import EmptyState from '../../components/EmptyState';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { useAuth } from '../../context/AuthContext';
import { MATCH_FORMATS } from '../../utils/cricketConstants';
import { fetchMatches } from '../../services/api/matchesApi';
import { fetchMyPlayerProfileApi } from '../../services/api/playersApi';
import { fetchTeams } from '../../services/api/teamsApi';
import { fetchTournaments } from '../../services/api/tournamentsApi';
import { fetchLiveScore } from '../../services/api/scoringApi';
import {
  fetchExternalMatchesApi,
  fetchExternalScorecardApi,
  fetchExternalUpcomingMatchesApi,
} from '../../services/api/externalCricketApi';
import '../../styles/home.css';
import '../../styles/matches.css';

const BASE_STATUS_TABS = [
  { id: '', label: 'All Matches' },
  { id: 'LIVE', label: 'Live' },
  { id: 'UPCOMING', label: 'Upcoming' },
  { id: 'COMPLETED', label: 'Completed' },
  { id: 'ABANDONED', label: 'Abandoned' },
  { id: 'EXTERNAL_REAL', label: 'External (REAL)' },
];

export default function Matches() {
  const { isAuthenticated, isAdmin, user } = useAuth();
  const [matches, setMatches] = useState([]);
  const [myTeamId, setMyTeamId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [statusFilter, setStatusFilter] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [formatFilter, setFormatFilter] = useState('');
  const [teamFilter, setTeamFilter] = useState('');
  const [tournamentFilter, setTournamentFilter] = useState('');
  const [dateFilter, setDateFilter] = useState('');
  const [sortOption, setSortOption] = useState('matchDate:asc');
  const [page, setPage] = useState(0);
  const [pageMeta, setPageMeta] = useState({ totalPages: 0, totalElements: 0 });
  const [teamsPool, setTeamsPool] = useState([]);
  const [tournamentsPool, setTournamentsPool] = useState([]);
  const [externalData, setExternalData] = useState(null);
  const [externalSubTab, setExternalSubTab] = useState('all');
  const [selectedExternalScorecard, setSelectedExternalScorecard] = useState(null);

  const statusTabs = isAuthenticated
    ? [...BASE_STATUS_TABS, { id: 'MY_MATCHES', label: 'My Matches' }]
    : BASE_STATUS_TABS;

  useEffect(() => {
    fetchTeams({ size: 50 })
      .then((res) => setTeamsPool(res?.items || []))
      .catch(() => setTeamsPool([]));
    fetchTournaments({ size: 50 })
      .then((res) => setTournamentsPool(res?.items || []))
      .catch(() => setTournamentsPool([]));
  }, []);

  useEffect(() => {
    if (!isAuthenticated) {
      setMyTeamId(null);
      return;
    }
    fetchMyPlayerProfileApi()
      .then((p) => setMyTeamId(p?.currentTeamId || null))
      .catch(() => {});
  }, [isAuthenticated]);

  useEffect(() => {
    let active = true;
    const timer = setTimeout(async () => {
      setLoading(true);
      setError('');
      try {
        if (statusFilter === 'EXTERNAL_REAL') {
          const ext = externalSubTab === 'upcoming'
            ? await fetchExternalUpcomingMatchesApi()
            : await fetchExternalMatchesApi();
          if (active) {
            setExternalData(ext);
            setMatches([]);
          }
          return;
        }
        setExternalData(null);
        const isMyMatches = statusFilter === 'MY_MATCHES';
        const [sortBy, sortDir] = sortOption.split(':');
        const paged = await fetchMatches({
          search: searchQuery.trim() || undefined,
          status: !isMyMatches && statusFilter ? statusFilter : undefined,
          format: formatFilter || undefined,
          teamId: teamFilter ? Number(teamFilter) : undefined,
          tournamentId: tournamentFilter ? Number(tournamentFilter) : undefined,
          matchDate: dateFilter || undefined,
          page,
          size: 12,
          sortBy,
          sortDir,
        });
        if (active) {
          setPageMeta({
            totalPages: paged?.totalPages ?? 0,
            totalElements: paged?.totalElements ?? 0,
          });
        }
        const rawItems = paged?.items || [];
        const filteredRaw = isMyMatches && user
          ? rawItems.filter(
              (m) =>
                m.createdById === user.id ||
                m.team1CaptainId === user.id ||
                m.team2CaptainId === user.id ||
                (myTeamId && (m.team1Id === myTeamId || m.team2Id === myTeamId))
            )
          : rawItems;

        const items = filteredRaw.map((m) => ({
          id: m.id,
          matchTitle: m.matchTitle,
          createdById: m.createdById,
          team1CaptainId: m.team1CaptainId,
          team2CaptainId: m.team2CaptainId,
          tournamentName: m.tournamentName || 'CricketHub Fixture',
          format: m.format,
          overs: m.overs,
          date: m.matchDate,
          time: m.matchTime,
          venue: m.venue,
          status:
            m.status === 'LIVE'
              ? 'Live'
              : m.status === 'COMPLETED'
                ? 'Completed'
                : m.status === 'ABANDONED'
                  ? 'Abandoned'
                  : 'Upcoming',
          result: m.resultSummary,
          team1: {
            id: m.team1Id,
            name: m.team1Name,
            shortCode: m.team1ShortCode || 'T1',
            crestTheme: 'emerald',
          },
          team2: {
            id: m.team2Id,
            name: m.team2Name,
            shortCode: m.team2ShortCode || 'T2',
            crestTheme: 'navy',
          },
        }));
        const uniqueLiveIds = [...new Set(items.filter((i) => i.status === 'Live').map((i) => i.id))];
        const liveScoreMap = {};
        if (uniqueLiveIds.length > 0) {
          const scoreEntries = await Promise.allSettled(
            uniqueLiveIds.map(async (matchId) => [matchId, await fetchLiveScore(matchId)])
          );
          scoreEntries.forEach((entry) => {
            if (entry.status === 'fulfilled' && entry.value?.[1]?.battingTeamName) {
              const [matchId, ls] = entry.value;
              liveScoreMap[matchId] = {
                battingTeamName: ls.battingTeamName,
                runs: ls.totalRuns ?? 0,
                wickets: ls.totalWickets ?? 0,
                legalBalls: ls.totalLegalBalls ?? 0,
              };
            }
          });
        }
        const liveHydrated = items.map((item) =>
          liveScoreMap[item.id] ? { ...item, innings: liveScoreMap[item.id] } : item
        );
        if (active) setMatches(liveHydrated);
      } catch (err) {
        if (active) {
          setError(err.normalizedMessage || 'Failed to load matches from backend.');
          setMatches([]);
        }
      } finally {
        if (active) setLoading(false);
      }
    }, 250);

    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [searchQuery, statusFilter, externalSubTab, formatFilter, teamFilter, tournamentFilter, dateFilter, sortOption, page, myTeamId, user]);

  useEffect(() => {
    setPage(0);
  }, [searchQuery, statusFilter, formatFilter, teamFilter, tournamentFilter, dateFilter, sortOption]);

  const hasActiveFilters = Boolean(
    searchQuery.trim() || statusFilter || formatFilter || teamFilter || tournamentFilter || dateFilter
  );

  return (
    <>
      <section className="page-header">
        <div className="container">
          <SectionTitle
            eyebrow="Fixtures & Live Center"
            title="Cricket Matches"
            subtitle="Browse upcoming fixtures, live clashes, and completed match results."
            action={
              isAuthenticated ? (
                <Link to="/matches/create" className="btn btn-primary btn-lg">
                  <Plus size={18} />
                  Schedule Match
                </Link>
              ) : null
            }
          />
        </div>
      </section>

      <section className="section">
        <div className="container">
          <div className="teams-toolbar" role="search">
            <div className="teams-filter-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(175px, 1fr))' }}>
              <div className="teams-search-wrap">
                <Search size={17} className="teams-search-icon" aria-hidden="true" />
                <input
                  type="search"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="Search team, tournament, or venue..."
                  aria-label="Search matches"
                  className="teams-search-input"
                />
              </div>

              <select
                value={formatFilter}
                onChange={(e) => setFormatFilter(e.target.value)}
                aria-label="Filter by format"
                className="teams-filter-select"
              >
                <option value="">All Formats</option>
                {MATCH_FORMATS.map((fmt) => (
                  <option key={fmt} value={fmt}>
                    {fmt}
                  </option>
                ))}
              </select>

              <select
                value={teamFilter}
                onChange={(e) => setTeamFilter(e.target.value)}
                aria-label="Filter by team"
                className="teams-filter-select"
              >
                <option value="">All Teams</option>
                {teamsPool.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.name}
                  </option>
                ))}
              </select>

              <select
                value={tournamentFilter}
                onChange={(e) => setTournamentFilter(e.target.value)}
                aria-label="Filter by tournament"
                className="teams-filter-select"
              >
                <option value="">All Tournaments</option>
                {tournamentsPool.map((tr) => (
                  <option key={tr.id} value={tr.id}>
                    {tr.name}
                  </option>
                ))}
              </select>

              <input
                type="date"
                value={dateFilter}
                onChange={(e) => setDateFilter(e.target.value)}
                aria-label="Filter by match date"
                className="teams-filter-select"
              />

              <select
                value={sortOption}
                onChange={(e) => setSortOption(e.target.value)}
                aria-label="Sort matches"
                className="teams-filter-select"
              >
                <option value="matchDate:asc">Date: Soonest First</option>
                <option value="matchDate:desc">Date: Latest First</option>
                <option value="matchTitle:asc">Title: A–Z</option>
              </select>

              {hasActiveFilters && (
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => {
                    setSearchQuery('');
                    setStatusFilter('');
                    setFormatFilter('');
                    setTeamFilter('');
                    setTournamentFilter('');
                    setDateFilter('');
                  }}
                >
                  <RotateCcw size={15} /> Clear
                </button>
              )}
            </div>
          </div>

          <div className="matches-category-tabs" role="tablist">
            {statusTabs.map((tab) => (
              <button
                key={tab.id || 'all'}
                type="button"
                role="tab"
                aria-selected={statusFilter === tab.id}
                onClick={() => setStatusFilter(tab.id)}
                className={`match-cat-btn ${
                  statusFilter === tab.id ? 'match-cat-btn--active' : ''
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>

          {error && (
            <div className="auth-alert auth-alert--error" role="alert">
              <AlertCircle size={18} className="auth-alert__icon" />
              <span>{error}</span>
            </div>
          )}

          {loading ? (
            <LoadingSkeleton count={6} />
          ) : statusFilter === 'EXTERNAL_REAL' ? (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
              <div className="dash-panel" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '0.75rem' }}>
                <div>
                  <h2 className="dash-panel__title">International &amp; External Matches</h2>
                  <p className="team-card__summary">
                    Provider: {externalData?.provider || 'CricketData.org'}
                    {externalData?.fetchedAt
                      ? ` • Cached at ${new Date(externalData.fetchedAt).toLocaleString()}`
                      : ''}
                  </p>
                </div>
                <div style={{ display: 'flex', gap: '0.5rem' }}>
                  <button
                    type="button"
                    className={`btn btn-sm ${externalSubTab === 'all' ? 'btn-primary' : 'btn-secondary'}`}
                    onClick={() => setExternalSubTab('all')}
                  >
                    All External
                  </button>
                  <button
                    type="button"
                    className={`btn btn-sm ${externalSubTab === 'upcoming' ? 'btn-primary' : 'btn-secondary'}`}
                    onClick={() => setExternalSubTab('upcoming')}
                  >
                    Upcoming International
                  </button>
                </div>
              </div>

              {!externalData?.configured ? (
                <div className="auth-alert auth-alert--info" role="note">
                  <span>
                    {externalData?.message ||
                      'External cricket data is not configured. Set CRICKET_API_KEY on the backend to enable REAL feeds.'}
                  </span>
                </div>
              ) : (
                <>
                  {externalData?.message && (
                    <div className="auth-alert auth-alert--error" role="alert">
                      <AlertCircle size={18} className="auth-alert__icon" />
                      <span>{externalData.message}</span>
                    </div>
                  )}

                  {(externalData?.items || []).length === 0 ? (
                    <EmptyState
                      icon={Trophy}
                      title="No external matches available"
                      reason="No external fixtures returned by the cricket data provider."
                    />
                  ) : (
                    <div className="cards-grid">
                      {externalData.items.map((em) => (
                        <article key={em.externalId} className="ch-card">
                          <div style={{ display: 'flex', justifyContent: 'space-between', gap: '0.5rem', marginBottom: '0.4rem' }}>
                            <span className="dash-badge">EXTERNAL ({em.sourceMode || 'REAL'})</span>
                            <span className="dash-badge dash-badge--neutral">{em.matchType || 'CRICKET'}</span>
                          </div>
                          <h3 style={{ fontSize: '1.05rem', marginBottom: '0.35rem' }}>{em.name}</h3>
                          <p className="team-card__summary">{em.status}</p>
                          <p className="team-card__summary" style={{ fontSize: '0.82rem' }}>{em.venue} &bull; {em.date}</p>
                          {(em.scores || []).map((sc, idx) => (
                            <p key={`${em.externalId}-${sc.inning || idx}`} style={{ fontSize: '0.86rem', margin: '0.2rem 0 0' }}>
                              {sc.inning}: <strong>{sc.r}/{sc.w}</strong> ({sc.o} ov)
                            </p>
                          ))}
                          <div style={{ marginTop: '0.65rem' }}>
                            <button
                              type="button"
                              className="btn btn-sm btn-secondary"
                              onClick={async () => {
                                try {
                                  const sc = await fetchExternalScorecardApi(em.externalId);
                                  setSelectedExternalScorecard(sc);
                                } catch {
                                  setSelectedExternalScorecard({ name: em.name, message: 'Unable to load external scorecard.' });
                                }
                              }}
                            >
                              External Details
                            </button>
                          </div>
                        </article>
                      ))}
                    </div>
                  )}

                  {selectedExternalScorecard && (
                    <div className="dash-panel">
                      <div className="dash-panel__header">
                        <h3 className="dash-panel__title">{selectedExternalScorecard.name || 'External Match Details'}</h3>
                        <button
                          type="button"
                          className="btn btn-sm btn-ghost"
                          onClick={() => setSelectedExternalScorecard(null)}
                        >
                          Close
                        </button>
                      </div>
                      <p className="team-card__summary">{selectedExternalScorecard.status}</p>
                      {selectedExternalScorecard.message && (
                        <p className="team-card__summary">{selectedExternalScorecard.message}</p>
                      )}
                      {(selectedExternalScorecard.scores || []).map((sc, idx) => (
                        <p key={idx} style={{ fontSize: '0.9rem', margin: '0.25rem 0' }}>
                          {sc.inning}: <strong>{sc.r}/{sc.w}</strong> ({sc.o} ov)
                        </p>
                      ))}
                    </div>
                  )}
                </>
              )}
            </div>
          ) : matches.length === 0 ? (
            <EmptyState
              icon={Trophy}
              title={
                statusFilter === 'COMPLETED'
                  ? 'No completed matches yet'
                  : statusFilter === 'LIVE'
                    ? 'No live matches right now'
                    : statusFilter === 'UPCOMING'
                      ? 'No upcoming fixtures scheduled'
                      : 'No matches scheduled yet'
              }
              reason={
                statusFilter === 'COMPLETED'
                  ? 'Finished matches and full scorecards will appear here.'
                  : 'Schedule a match between two clubs to track availability, Playing XI, and live scores.'
              }
              primaryAction={
                isAuthenticated
                  ? { label: 'Schedule a Match', to: '/matches/create' }
                  : { label: 'Sign up to Schedule', to: '/register' }
              }
              secondaryAction={
                hasActiveFilters
                  ? {
                      label: 'Clear Filters',
                      onClick: () => {
                        setSearchQuery('');
                        setStatusFilter('');
                        setFormatFilter('');
                        setTeamFilter('');
                        setTournamentFilter('');
                        setDateFilter('');
                      },
                    }
                  : undefined
              }
            />
          ) : (
            <>
              <div className="cards-grid">
                {matches.map((match) => (
                  <MatchCard key={match.id} match={match} />
                ))}
              </div>
              {pageMeta.totalPages > 1 && (
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: '1.5rem', gap: '0.75rem', flexWrap: 'wrap' }}>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    disabled={page <= 0}
                    onClick={() => setPage((p) => Math.max(0, p - 1))}
                  >
                    Previous
                  </button>
                  <span className="team-card__summary">
                    Page {page + 1} of {pageMeta.totalPages} ({pageMeta.totalElements} matches)
                  </span>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    disabled={page + 1 >= pageMeta.totalPages}
                    onClick={() => setPage((p) => p + 1)}
                  >
                    Next
                  </button>
                </div>
              )}
            </>
          )}
        </div>
      </section>
    </>
  );
}
