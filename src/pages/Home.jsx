import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  ArrowRight,
  Calendar,
  CalendarCheck,
  Radio,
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
import BackendHealthBanner from '../components/BackendHealthBanner';
import { useAuth } from '../context/AuthContext';
import { fetchTeams } from '../services/api/teamsApi';
import { fetchMatches } from '../services/api/matchesApi';
import { fetchPlayers } from '../services/api/playersApi';
import {
  fetchTournamentPointsTableApi,
  fetchTournaments,
} from '../services/api/tournamentsApi';
import { resolveUploadUrl } from '../services/api/userProfileApi';
import { getInitials } from '../utils/cricketConstants';
import '../styles/home.css';

function mapMatchForCard(m) {
  return {
    id: m.id,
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
  const [apiError, setApiError] = useState('');
  const [teams, setTeams] = useState([]);
  const [liveMatches, setLiveMatches] = useState([]);
  const [upcomingMatches, setUpcomingMatches] = useState([]);
  const [recentResults, setRecentResults] = useState([]);
  const [players, setPlayers] = useState([]);
  const [tournaments, setTournaments] = useState([]);
  const [standingsData, setStandingsData] = useState(null);
  const [counts, setCounts] = useState({
    teams: 0,
    players: 0,
    matches: 0,
    tournaments: 0,
  });

  useEffect(() => {
    let active = true;
    Promise.allSettled([
      fetchTeams({ size: 6 }),
      fetchMatches({ size: 20 }),
      fetchPlayers({ size: 4 }),
      fetchTournaments({ size: 3 }),
    ])
      .then(async ([teamsRes, matchesRes, playersRes, tournamentsRes]) => {
        if (!active) return;
        const tData = teamsRes.status === 'fulfilled' ? teamsRes.value : null;
        const mData = matchesRes.status === 'fulfilled' ? matchesRes.value : null;
        const pData = playersRes.status === 'fulfilled' ? playersRes.value : null;
        const trData = tournamentsRes.status === 'fulfilled' ? tournamentsRes.value : null;

        const failed = [teamsRes, matchesRes, playersRes, tournamentsRes].filter(
          (r) => r.status === 'rejected'
        );
        if (failed.length > 0) {
          setApiError(
            failed[0].reason?.normalizedMessage ||
              'Some CricketHub backend data could not be loaded. Please check the API server.'
          );
        } else {
          setApiError('');
        }

        const allMatches = (mData?.items || []).map(mapMatchForCard);
        const trList = trData?.items || [];

        setTeams(tData?.items || []);
        setLiveMatches(allMatches.filter((m) => m.status === 'Live'));
        setUpcomingMatches(allMatches.filter((m) => m.status === 'Upcoming').slice(0, 6));
        setRecentResults(allMatches.filter((m) => m.status === 'Completed').slice(0, 4));
        setPlayers(pData?.items || []);
        setTournaments(trList);
        setCounts({
          teams: tData?.totalElements ?? 0,
          matches: mData?.totalElements ?? 0,
          players: pData?.totalElements ?? 0,
          tournaments: trData?.totalElements ?? trList.length,
        });

        if (trList.length > 0) {
          try {
            const pts = await fetchTournamentPointsTableApi(trList[0].id);
            if (active) setStandingsData(pts);
          } catch {
            // Standings may not be populated yet
          }
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, []);

  return (
    <>
      <BackendHealthBanner />

      {apiError && (
        <div className="container" style={{ paddingTop: '1rem' }}>
          <div className="auth-alert auth-alert--error" role="alert">
            <span>{apiError}</span>
          </div>
        </div>
      )}

      {/* 1 & 2. Welcome / Introduction + Explore Teams & Get Started */}
      <Hero />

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
          ) : players.length === 0 ? (
            <EmptyState
              icon={User}
              title="No player profiles registered yet"
              reason="Register via Mobile OTP and complete your player profile to appear in the directory."
              primaryAction={{ label: 'View Players', to: '/players' }}
            />
          ) : (
            <div className="players-spotlight-grid">
              {players.map((p) => {
                const avatar = resolveUploadUrl(p.avatarUrl || p.profileImageUrl);
                return (
                  <Link key={p.id} to={`/players/${p.id}`} className="player-spotlight-card">
                    <div className="player-spotlight-card__avatar">
                      {avatar ? <img src={avatar} alt={p.fullName} /> : getInitials(p.fullName)}
                    </div>
                    <div className="player-spotlight-card__meta">
                      <h3 className="player-spotlight-card__name">{p.fullName}</h3>
                      <p className="player-spotlight-card__role">{p.playingRole || 'Player'}</p>
                      <p className="player-spotlight-card__team">
                        {p.currentTeamName || p.nationality || 'Free Agent'}
                      </p>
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
    </>
  );
}
