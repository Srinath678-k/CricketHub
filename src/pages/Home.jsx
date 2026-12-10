import { useCallback, useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  AlertCircle,
  ArrowRight,
  Calendar,
  CalendarCheck,
  Newspaper,
  Radio,
  RotateCcw,
  Shield,
  Trophy,
  User,
} from 'lucide-react';
import Hero from '../components/Hero';
import SectionTitle from '../components/SectionTitle';
import TeamCard from '../components/TeamCard';
import MatchCard from '../components/matches/MatchCard';
import PointsTable from '../components/tournaments/PointsTable';
import EmptyState from '../components/EmptyState';
import LoadingSkeleton from '../components/LoadingSkeleton';
import { useAuth } from '../context/AuthContext';
import { fetchTeams } from '../services/api/teamsApi';
import { fetchMatches, fetchMyLiveMatches } from '../services/api/matchesApi';
import { fetchPlayers } from '../services/api/playersApi';
import { fetchPlayerStatistics } from '../services/api/analyticsApi';
import { fetchLiveScore } from '../services/api/scoringApi';
import { fetchCommunityPostsApi } from '../services/api/communityApi';
import {
  fetchTournamentPointsTableApi,
  fetchTournaments,
} from '../services/api/tournamentsApi';
import { fetchExternalLiveMatchesApi } from '../services/api/externalCricketApi';
import { resolveUploadUrl } from '../services/api/userProfileApi';
import { getInitials } from '../utils/cricketConstants';
import '../styles/home.css';

function mapMatchForCard(m) {
  return {
    id: m.id,
    matchTitle: m.matchTitle,
    tournamentName: m.tournamentName,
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
          : m.status === 'CANCELLED'
            ? 'Cancelled'
            : 'Upcoming',
    result: m.resultSummary,
    team1: {
      id: m.team1Id,
      name: m.team1Name,
      shortCode: m.team1ShortCode || 'T1',
    },
    team2: {
      id: m.team2Id,
      name: m.team2Name,
      shortCode: m.team2ShortCode || 'T2',
    },
  };
}

export default function Home() {
  const { isAuthenticated } = useAuth();
  const [loading, setLoading] = useState(true);
  const [sectionErrors, setSectionErrors] = useState({
    teams: '',
    matches: '',
    players: '',
    tournaments: '',
  });
  const [teams, setTeams] = useState([]);
  const [liveMatches, setLiveMatches] = useState([]);
  const [myLiveMatches, setMyLiveMatches] = useState([]);
  const [upcomingMatches, setUpcomingMatches] = useState([]);
  const [recentResults, setRecentResults] = useState([]);
  const [players, setPlayers] = useState([]);
  const [playerStatsMap, setPlayerStatsMap] = useState({});
  const [tournaments, setTournaments] = useState([]);
  const [standingsData, setStandingsData] = useState(null);
  const [externalLive, setExternalLive] = useState(null);
  const [newsPosts, setNewsPosts] = useState([]);
  const loadSeqRef = useRef(0);
  const [counts, setCounts] = useState({
    teams: 0,
    players: 0,
    matches: 0,
    tournaments: 0,
  });

  const loadHomeData = useCallback(async () => {
    const seq = ++loadSeqRef.current;
    setLoading(true);
    const [teamsRes, matchesRes, playersRes, tournamentsRes, extRes, newsRes] = await Promise.allSettled([
      fetchTeams({ size: 6 }),
      fetchMatches({ size: 20 }),
      fetchPlayers({ size: 4 }),
      fetchTournaments({ size: 3 }),
      fetchExternalLiveMatchesApi(),
      fetchCommunityPostsApi({ size: 3 }),
    ]);
    if (loadSeqRef.current !== seq) return;

    const tData = teamsRes.status === 'fulfilled' ? teamsRes.value : null;
    const mData = matchesRes.status === 'fulfilled' ? matchesRes.value : null;
    const pData = playersRes.status === 'fulfilled' ? playersRes.value : null;
    const trData = tournamentsRes.status === 'fulfilled' ? tournamentsRes.value : null;
    setExternalLive(extRes.status === 'fulfilled' ? extRes.value : null);
    setNewsPosts(newsRes.status === 'fulfilled' ? newsRes.value?.items || [] : []);

    setSectionErrors({
      teams: teamsRes.status === 'rejected'
        ? teamsRes.reason?.normalizedMessage || 'Unable to load teams.'
        : '',
      matches: matchesRes.status === 'rejected'
        ? matchesRes.reason?.normalizedMessage || 'Unable to load matches.'
        : '',
      players: playersRes.status === 'rejected'
        ? playersRes.reason?.normalizedMessage || 'Unable to load players.'
        : '',
      tournaments: tournamentsRes.status === 'rejected'
        ? tournamentsRes.reason?.normalizedMessage || 'Unable to load tournaments.'
        : '',
    });

    const allMatches = (mData?.items || []).map(mapMatchForCard);
    const trList = trData?.items || [];
    const liveList = [...new Map(allMatches.filter((m) => m.status === 'Live').map((m) => [m.id, m])).values()];

    const liveWithScores = await Promise.all(
      liveList.slice(0, 6).map(async (m) => {
        try {
          const ls = await fetchLiveScore(m.id);
          if (ls && ls.battingTeamName) {
            return {
              ...m,
              innings: {
                battingTeamName: ls.battingTeamName,
                runs: ls.totalRuns ?? 0,
                wickets: ls.totalWickets ?? 0,
                legalBalls: ls.totalLegalBalls ?? 0,
              },
            };
          }
        } catch {
          // Keep match card without score if innings not started
        }
        return m;
      })
    );
    if (loadSeqRef.current !== seq) return;

    const pList = [...new Map((pData?.items || []).map((p) => [p.id, p])).values()];
    setTeams(tData?.items || []);
    setLiveMatches(liveWithScores);
    setUpcomingMatches(allMatches.filter((m) => m.status === 'Upcoming').slice(0, 6));
    setRecentResults(allMatches.filter((m) => m.status === 'Completed').slice(0, 4));
    setPlayers(pList);
    setTournaments(trList);
    setCounts({
      teams: tData?.totalElements ?? 0,
      matches: mData?.totalElements ?? 0,
      players: pData?.totalElements ?? 0,
      tournaments: trData?.totalElements ?? trList.length,
    });

    if (pList.length > 0) {
      Promise.allSettled(pList.map((p) => fetchPlayerStatistics(p.id))).then((statsRes) => {
        if (loadSeqRef.current !== seq) return;
        const nextMap = {};
        statsRes.forEach((r, idx) => {
          if (r.status === 'fulfilled' && r.value) {
            nextMap[pList[idx].id] = r.value;
          }
        });
        setPlayerStatsMap(nextMap);
      });
    }

    if (trList.length > 0) {
      try {
        const pts = await fetchTournamentPointsTableApi(trList[0].id);
        if (loadSeqRef.current === seq) setStandingsData(pts);
      } catch {
        if (loadSeqRef.current === seq) setStandingsData(null);
      }
    }
    setLoading(false);
  }, []);

  useEffect(() => {
    loadHomeData();
  }, [loadHomeData]);

  useEffect(() => {
    if (!isAuthenticated) {
      setMyLiveMatches([]);
      return;
    }
    let active = true;
    fetchMyLiveMatches()
      .then((list) => {
        if (active) setMyLiveMatches(Array.isArray(list) ? list : []);
      })
      .catch(() => {
        if (active) setMyLiveMatches([]);
      });
    return () => {
      active = false;
    };
  }, [isAuthenticated]);

  const renderSectionError = (message) => (
    <div className="auth-alert auth-alert--error" role="alert" style={{ justifyContent: 'space-between', flexWrap: 'wrap' }}>
      <span style={{ display: 'inline-flex', alignItems: 'center', gap: '0.5rem' }}>
        <AlertCircle size={18} className="auth-alert__icon" />
        <span>{message}</span>
      </span>
      <button type="button" className="btn btn-sm btn-secondary" onClick={loadHomeData}>
        <RotateCcw size={14} /> Retry
      </button>
    </div>
  );

  return (
    <>
      {/* 1 & 2. Welcome / Introduction + Explore Teams & Get Started */}
      <Hero />

      {/* Continue Scoring (logged-in scorers with LIVE matches) */}
      {isAuthenticated && myLiveMatches.length > 0 && (
        <section className="section" aria-label="Continue Scoring">
          <div className="container">
            <SectionTitle
              eyebrow="Your Live Matches"
              title="Continue Scoring"
              subtitle="Resume ball-by-ball scoring right where you left off."
            />
            <div className="cards-grid">
              {myLiveMatches.map((m) => (
                <article key={m.matchId} className="ch-card" style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '0.5rem' }}>
                    <span className="match-card__status match-status--live">
                      <span className="match-card__status-dot" aria-hidden="true" />
                      LIVE &bull; {m.format}
                    </span>
                    <span className="dash-badge dash-badge--neutral">{m.oversLimit} ov</span>
                  </div>
                  <h3 style={{ fontSize: '1.08rem', margin: 0 }}>
                    {m.team1Name} vs {m.team2Name}
                  </h3>
                  <p className="match-card__score-line" style={{ margin: 0 }}>
                    {m.battingTeamName}: <strong>{m.totalRuns}/{m.totalWickets}</strong> ({m.oversCompleted} ov)
                  </p>
                  <Link to={`/matches/${m.matchId}/score`} className="btn btn-primary btn-sm">
                    <Radio size={15} /> Continue Scoring
                  </Link>
                </article>
              ))}
            </div>
          </div>
        </section>
      )}

      {/* Live Now (shown at top when any match is live) */}
      {!loading && liveMatches.length > 0 && (
        <section className="section section-alt" aria-label="Live Now">
          <div className="container">
            <SectionTitle
              eyebrow="Live Now"
              title="Live Now"
              subtitle="Watch live matches updating ball-by-ball in real time."
              action={
                <Link to="/matches" className="btn btn-secondary">
                  Match Center <ArrowRight size={16} />
                </Link>
              }
            />
            <div className="cards-grid">
              {liveMatches.map((match) => (
                <MatchCard key={match.id} match={match} />
              ))}
            </div>
          </div>
        </section>
      )}

      {/* 3. Platform Statistics */}
      <section className="section section-alt" aria-label="Platform Statistics">
        <div className="container">
          <div className="features-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(210px, 1fr))' }}>
            <div className="ch-card">
              <span className="feature-card__desc">Active Clubs &amp; Teams</span>
              <strong style={{ fontSize: '2rem', display: 'block', marginTop: '0.35rem' }}>
                {counts.teams}
              </strong>
            </div>
            <div className="ch-card">
              <span className="feature-card__desc">Registered Players</span>
              <strong style={{ fontSize: '2rem', display: 'block', marginTop: '0.35rem' }}>
                {counts.players}
              </strong>
            </div>
            <div className="ch-card">
              <span className="feature-card__desc">Matches Scheduled</span>
              <strong style={{ fontSize: '2rem', display: 'block', marginTop: '0.35rem' }}>
                {counts.matches}
              </strong>
            </div>
            <div className="ch-card">
              <span className="feature-card__desc">Tournaments</span>
              <strong style={{ fontSize: '2rem', display: 'block', marginTop: '0.35rem' }}>
                {counts.tournaments}
              </strong>
            </div>
          </div>
        </div>
      </section>

      {/* 4. Live Matches */}
      <section className="section" aria-labelledby="live-matches-heading">
        <div className="container">
          <SectionTitle
            eyebrow="Live Action"
            title="Live Matches"
            subtitle="Real-time ball-by-ball scoring powered by WebSocket updates."
            action={
              <Link to="/matches" className="btn btn-secondary">
                Match Center <ArrowRight size={16} />
              </Link>
            }
          />

          {loading ? (
            <LoadingSkeleton count={3} />
          ) : sectionErrors.matches ? (
            renderSectionError(sectionErrors.matches)
          ) : liveMatches.length === 0 ? (
            <EmptyState
              icon={Radio}
              title="No live matches in progress"
              reason="Start scoring a scheduled fixture to broadcast live ball-by-ball updates here."
              primaryAction={
                isAuthenticated
                  ? { label: 'Schedule a Match', to: '/matches/create' }
                  : { label: 'Browse Matches', to: '/matches' }
              }
            />
          ) : (
            <div className="cards-grid">
              {liveMatches.map((match) => (
                <MatchCard key={match.id} match={match} />
              ))}
            </div>
          )}

          {/* External REAL Live Feed Separation */}
          {externalLive && (
            <div style={{ marginTop: '1.5rem' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '0.75rem', flexWrap: 'wrap', marginBottom: '0.75rem' }}>
                <span className="dash-badge">
                  {externalLive.configured ? 'REAL • External Provider' : 'External Provider Status'}
                </span>
                {externalLive.lastUpdatedAt && (
                  <span className="team-card__summary" style={{ fontSize: '0.8rem' }}>
                    Last updated: {new Date(externalLive.lastUpdatedAt).toLocaleTimeString()}
                  </span>
                )}
              </div>

              {!externalLive.configured ? (
                <div className="auth-alert auth-alert--info" role="note">
                  <span>{externalLive.message}</span>
                </div>
              ) : externalLive.message ? (
                renderSectionError(externalLive.message)
              ) : (externalLive.items || []).length === 0 ? (
                <p className="team-card__summary">No live international/external matches reported right now.</p>
              ) : (
                <div className="cards-grid">
                  {externalLive.items.slice(0, 6).map((em) => (
                    <article key={em.externalId} className="ch-card">
                      <div style={{ display: 'flex', justifyContent: 'space-between', gap: '0.5rem', marginBottom: '0.4rem' }}>
                        <span className="dash-badge">REAL</span>
                        <span className="dash-badge dash-badge--neutral">{em.matchType || 'CRICKET'}</span>
                      </div>
                      <h3 style={{ fontSize: '1.02rem', marginBottom: '0.3rem' }}>{em.name}</h3>
                      <p className="team-card__summary">{em.status}</p>
                      {(em.scores || []).map((sc, idx) => (
                        <p key={`${em.externalId}-${sc.inning || idx}`} style={{ fontSize: '0.85rem', margin: '0.2rem 0 0' }}>
                          {sc.inning}: <strong>{sc.r}/{sc.w}</strong> ({sc.o} ov)
                        </p>
                      ))}
                    </article>
                  ))}
                </div>
              )}
            </div>
          )}
        </div>
      </section>

      {/* 5. Upcoming Fixtures */}
      <section className="section section-alt" aria-labelledby="upcoming-fixtures-heading">
        <div className="container">
          <SectionTitle
            eyebrow="Match Schedule"
            title="Upcoming Fixtures"
            subtitle="Upcoming club and tournament fixtures ready for squad selection."
            action={
              upcomingMatches.length > 0 ? (
                <Link to="/matches" className="btn btn-secondary">
                  View All Fixtures <ArrowRight size={16} />
                </Link>
              ) : null
            }
          />

          {loading ? (
            <LoadingSkeleton count={3} />
          ) : sectionErrors.matches ? (
            renderSectionError(sectionErrors.matches)
          ) : upcomingMatches.length === 0 ? (
            <EmptyState
              icon={CalendarCheck}
              title="No upcoming fixtures scheduled"
              reason="Captains and organizers can schedule upcoming matches and select Playing XIs."
              primaryAction={
                isAuthenticated
                  ? { label: 'Schedule Match', to: '/matches/create' }
                  : { label: 'Sign Up to Play', to: '/register' }
              }
            />
          ) : (
            <div className="cards-grid">
              {upcomingMatches.map((match) => (
                <MatchCard key={match.id} match={match} />
              ))}
            </div>
          )}
        </div>
      </section>

      {/* 6. Active Teams */}
      <section className="section" aria-labelledby="active-teams-heading">
        <div className="container">
          <SectionTitle
            eyebrow="Clubs & Squads"
            title="Active Teams"
            subtitle="Explore cricket clubs competing on CricketHub."
            action={
              teams.length > 0 ? (
                <Link to="/teams" className="btn btn-secondary">
                  View All Teams <ArrowRight size={16} />
                </Link>
              ) : null
            }
          />

          {loading ? (
            <LoadingSkeleton count={3} />
          ) : sectionErrors.teams ? (
            renderSectionError(sectionErrors.teams)
          ) : teams.length === 0 ? (
            <EmptyState
              icon={Shield}
              title="No active clubs yet"
              reason="Create a team for your locality or join as a player to connect with captains."
              primaryAction={{ label: 'Create Team', to: '/teams/create' }}
              secondaryAction={{ label: 'Explore Teams', to: '/teams' }}
            />
          ) : (
            <div className="cards-grid">
              {teams.map((team) => (
                <TeamCard key={team.id} team={team} />
              ))}
            </div>
          )}
        </div>
      </section>

      {/* 7. Featured Players */}
      <section className="section section-alt" aria-labelledby="featured-players-heading">
        <div className="container">
          <SectionTitle
            eyebrow="Player Spotlight"
            title="Featured Players"
            subtitle="Cricketers building verified match stats and rankings on CricketHub."
            action={
              <Link to="/players" className="btn btn-secondary">
                All Players <ArrowRight size={16} />
              </Link>
            }
          />

          {loading ? (
            <LoadingSkeleton count={4} />
          ) : sectionErrors.players ? (
            renderSectionError(sectionErrors.players)
          ) : players.length === 0 ? (
            <EmptyState
              icon={User}
              title="No player profiles registered yet"
              reason="Register with email and complete your player profile to appear in the directory."
              primaryAction={{ label: 'View Players', to: '/players' }}
            />
          ) : (
            <div className="players-spotlight-grid">
              {players.map((p) => {
                const avatar = resolveUploadUrl(p.avatarUrl || p.profileImageUrl);
                const pStats = playerStatsMap[p.id];
                const runs = pStats?.batting?.totalRuns ?? 0;
                const wkts = pStats?.bowling?.wickets ?? 0;
                return (
                  <Link key={p.id} to={`/players/${p.id}`} className="player-spotlight-card">
                    <div className="player-spotlight-card__avatar">
                      {avatar ? (
                        <img
                          src={avatar}
                          alt={p.fullName}
                          onError={(e) => {
                            e.currentTarget.style.display = 'none';
                          }}
                        />
                      ) : (
                        getInitials(p.fullName)
                      )}
                    </div>
                    <div className="player-spotlight-card__meta">
                      <h3 className="player-spotlight-card__name">{p.fullName}</h3>
                      <p className="player-spotlight-card__role">
                        {p.playingRole || 'Player'}{p.nationality ? ` • ${p.nationality}` : ''}
                      </p>
                      <p className="player-spotlight-card__team">
                        {p.currentTeamName || 'Free Agent'} &bull; {runs} runs &bull; {wkts} wkts
                      </p>
                      <span className="auth-link" style={{ fontSize: '0.8rem', marginTop: '0.25rem', display: 'inline-block' }}>
                        View Profile &rarr;
                      </span>
                    </div>
                  </Link>
                );
              })}
            </div>
          )}
        </div>
      </section>

      {/* 8. Tournament Standings */}
      <section className="section" aria-labelledby="tournament-standings-heading">
        <div className="container">
          <SectionTitle
            eyebrow="Leagues & Cups"
            title="Tournament Standings"
            subtitle="Real-time points tables, Net Run Rate, and tournament highlights."
            action={
              <Link to="/tournaments" className="btn btn-secondary">
                All Tournaments <ArrowRight size={16} />
              </Link>
            }
          />

          {loading ? (
            <LoadingSkeleton count={2} />
          ) : sectionErrors.tournaments ? (
            renderSectionError(sectionErrors.tournaments)
          ) : tournaments.length === 0 ? (
            <EmptyState
              icon={Trophy}
              title="No tournaments created yet"
              reason="Organizers can launch league, group-stage, or knockout tournaments with automatic NRR standings."
              primaryAction={{ label: 'Browse Tournaments', to: '/tournaments' }}
            />
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '1.5rem' }}>
              {standingsData?.standings?.length > 0 && (
                <PointsTable
                  standings={standingsData.standings}
                  title={`${tournaments[0].name} — Points Table`}
                />
              )}

              <div className="cards-grid">
                {tournaments.map((t) => (
                  <Link key={t.id} to={`/tournaments/${t.id}`} className="team-card">
                    <div className="team-card__header">
                      <div>
                        <h3 className="team-card__name">{t.name}</h3>
                        <p className="team-card__meta">
                          {t.format || 'T20'} &bull; {t.tournamentType || 'LEAGUE'}
                        </p>
                      </div>
                      <span className="ch-badge">{t.status || 'UPCOMING'}</span>
                    </div>
                    <p className="team-card__summary">
                      {t.location || t.venueInfo || 'Venue TBA'}
                    </p>
                  </Link>
                ))}
              </div>
            </div>
          )}
        </div>
      </section>

      {/* 9. Recent Cricket Activity */}
      <section className="section section-alt" aria-labelledby="recent-activity-heading">
        <div className="container">
          <SectionTitle
            eyebrow="Completed Results"
            title="Recent Cricket Activity"
            subtitle="Latest completed matches, verified results, and scorecard links."
            action={
              <Link to="/rankings" className="btn btn-secondary">
                Rankings &amp; Leaders <ArrowRight size={16} />
              </Link>
            }
          />

          {loading ? (
            <LoadingSkeleton count={2} />
          ) : sectionErrors.matches ? (
            renderSectionError(sectionErrors.matches)
          ) : recentResults.length === 0 ? (
            <EmptyState
              icon={Activity}
              title="No completed match results yet"
              reason="Completed fixtures and their verified scorecards will appear here automatically."
              primaryAction={{ label: 'Explore Match Center', to: '/matches' }}
            />
          ) : (
            <div className="cards-grid">
              {recentResults.map((m) => (
                <Link key={m.id} to={`/matches/${m.id}`} className="ch-card ch-card--interactive">
                  <div style={{ display: 'flex', justifyContent: 'space-between', gap: '0.75rem', alignItems: 'center', marginBottom: '0.5rem' }}>
                    <span className="ch-badge">{m.format}</span>
                    <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)', display: 'inline-flex', alignItems: 'center', gap: '0.3rem' }}>
                      <Calendar size={13} /> {m.date}
                    </span>
                  </div>
                  <h3 style={{ fontSize: '1.05rem', marginBottom: '0.35rem' }}>
                    {m.team1.name} vs {m.team2.name}
                  </h3>
                  <p style={{ fontSize: '0.88rem', color: 'var(--text-muted)' }}>
                    {m.result || `Completed at ${m.venue}`}
                  </p>
                </Link>
              ))}
            </div>
          )}
        </div>
      </section>

      {/* 10. Cricket News & Community Updates */}
      <section className="section" aria-labelledby="cricket-news-heading">
        <div className="container">
          <SectionTitle
            eyebrow="Community & Updates"
            title="Cricket News &amp; Updates"
            subtitle="Verified club announcements, match recaps, and player milestones from CricketHub."
            action={
              <Link to={isAuthenticated ? '/dashboard/feed' : '/matches'} className="btn btn-secondary">
                Community Feed <ArrowRight size={16} />
              </Link>
            }
          />

          {loading ? (
            <LoadingSkeleton count={2} />
          ) : newsPosts.length === 0 ? (
            <EmptyState
              icon={Newspaper}
              title="No cricket news or updates published yet"
              reason="Community match recaps, player achievements, and club announcements will appear here once published."
              primaryAction={{
                label: isAuthenticated ? 'Publish an Update' : 'Explore Matches',
                to: isAuthenticated ? '/dashboard/feed' : '/matches',
              }}
            />
          ) : (
            <div className="cards-grid">
              {newsPosts.map((post) => (
                <article key={post.id} className="ch-card" style={{ display: 'flex', flexDirection: 'column', gap: '0.5rem' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '0.5rem' }}>
                    <span className="dash-badge dash-badge--neutral">{post.category}</span>
                    <span className="team-card__summary" style={{ fontSize: '0.78rem' }}>
                      {post.createdAt ? new Date(post.createdAt).toLocaleDateString() : ''}
                    </span>
                  </div>
                  <h3 style={{ fontSize: '1.05rem', margin: 0 }}>
                    {post.title || `${post.authorName} • CricketHub Update`}
                  </h3>
                  <p className="team-card__summary" style={{ margin: 0 }}>
                    {post.content && post.content.length > 140
                      ? `${post.content.slice(0, 139)}…`
                      : post.content}
                  </p>
                  <span style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>
                    By {post.authorName}
                  </span>
                </article>
              ))}
            </div>
          )}
        </div>
      </section>
    </>
  );
}
