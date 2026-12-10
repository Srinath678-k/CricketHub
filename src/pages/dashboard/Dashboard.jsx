import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  AlertCircle,
  BarChart3,
  Bell,
  Calendar,
  CalendarPlus,
  Heart,
  History,
  MessageSquare,
  Pencil,
  Radio,
  Shield,
  Trophy,
  User,
  Users,
} from 'lucide-react';
import StatCard from '../../components/dashboard/StatCard';
import EmptyState from '../../components/EmptyState';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import UserAvatar from '../../components/UserAvatar';
import { useAuth } from '../../context/AuthContext';
import { fetchMyDashboardApi, fetchUserActivityApi } from '../../services/api/userProfileApi';
import { fetchMyPlayerProfileApi } from '../../services/api/playersApi';
import { fetchMatches, fetchMyLiveMatches } from '../../services/api/matchesApi';
import { fetchPlayerStatistics } from '../../services/api/analyticsApi';
import { fetchCommunityPostsApi } from '../../services/api/communityApi';
import '../../styles/dashboard.css';

export default function Dashboard() {
  const { user, isCaptain, isOrganizer, isAdmin } = useAuth();
  const [dashboard, setDashboard] = useState(null);
  const [myPlayer, setMyPlayer] = useState(null);
  const [myStats, setMyStats] = useState(null);
  const [myMatches, setMyMatches] = useState([]);
  const [myLiveMatches, setMyLiveMatches] = useState([]);
  const [myPostsCount, setMyPostsCount] = useState(0);
  const [recentActivity, setRecentActivity] = useState([]);
  const [loading, setLoading] = useState(true);
  const [apiError, setApiError] = useState('');

  useEffect(() => {
    let active = true;
    setLoading(true);
    Promise.allSettled([
      fetchMyDashboardApi(),
      fetchMyPlayerProfileApi(),
      fetchUserActivityApi(),
      fetchMatches({ size: 30 }),
      fetchCommunityPostsApi({ size: 50 }),
      fetchMyLiveMatches().catch(() => []),
    ])
      .then(async ([dashRes, playerRes, actRes, matchesRes, postsRes, myLiveRes]) => {
        if (!active) return;
        if (dashRes.status === 'fulfilled') {
          setDashboard(dashRes.value);
        } else {
          setApiError(dashRes.reason?.normalizedMessage || 'Unable to load personalized dashboard.');
        }

        const pData = playerRes.status === 'fulfilled' ? playerRes.value : null;
        setMyPlayer(pData);
        if (pData?.id) {
          try {
            const stats = await fetchPlayerStatistics(pData.id);
            if (active) setMyStats(stats);
          } catch {
            // Player has no match stats yet
          }
        }

        const allMatches = matchesRes.status === 'fulfilled' ? matchesRes.value?.items || [] : [];
        const myTeamId = pData?.currentTeamId;
        const mine = allMatches.filter(
          (m) =>
            (user?.id &&
              (m.createdById === user.id ||
                m.team1CaptainId === user.id ||
                m.team2CaptainId === user.id)) ||
            (myTeamId && (m.team1Id === myTeamId || m.team2Id === myTeamId))
        );
        setMyMatches(mine.slice(0, 5));
        setMyLiveMatches(
          myLiveRes.status === 'fulfilled' && Array.isArray(myLiveRes.value)
            ? myLiveRes.value
            : []
        );

        const actList = actRes.status === 'fulfilled' && Array.isArray(actRes.value)
          ? actRes.value
          : [];
        setRecentActivity(actList.slice(0, 5));

        const postsList = postsRes.status === 'fulfilled' ? postsRes.value?.items || [] : [];
        const authored = user?.id ? postsList.filter((p) => p.authorId === user.id).length : 0;
        setMyPostsCount(authored);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [user?.id]);

  const firstName =
    dashboard?.profile?.fullName?.split(/\s+/)[0] ||
    user?.fullName?.split(/\s+/)[0] ||
    'Player';

  const displayName =
    dashboard?.profile?.fullName?.trim() ||
    user?.fullName?.trim() ||
    'CricketHub Player';

  const favoriteTeams = dashboard?.favoriteTeams || [];
  const favoritePlayers = dashboard?.favoritePlayers || [];
  const followedTournaments = dashboard?.followedTournaments || [];
  const upcomingMatches = dashboard?.upcomingFavoriteMatches || [];
  const recentResults = dashboard?.recentResults || [];
  const liveMatches = dashboard?.liveMatches || [];
  const latestNotifications = dashboard?.latestNotifications || [];

  return (
    <>
      {/* Mobile-First Profile Summary Card (320px - 767px) */}
      <section className="dash-mobile-profile" aria-label="Player Profile Summary">
        <div className="dash-mobile-profile__top">
          <UserAvatar
            user={dashboard?.profile || user}
            className="dash-mobile-profile__avatar"
          />
          <div className="dash-mobile-profile__meta">
            <h2 className="dash-mobile-profile__name">{displayName}</h2>
            <p className="dash-mobile-profile__sub">
              {user?.accountRole || 'PLAYER'}
              {dashboard?.profile?.favoriteFormat ? ` • ${dashboard.profile.favoriteFormat}` : ''}
              {dashboard?.profile?.country ? ` • ${dashboard.profile.country}` : ''}
            </p>
          </div>
          <Link to="/dashboard/profile" className="btn btn-sm btn-secondary">
            Profile
          </Link>
        </div>

        <div className="dash-quick-actions" aria-label="Quick Actions">
          <Link to="/dashboard/feed" className="dash-quick-action">
            <Radio size={17} aria-hidden="true" />
            <span>Cricket Feed</span>
          </Link>
          <Link to="/dashboard/statistics" className="dash-quick-action">
            <BarChart3 size={17} aria-hidden="true" />
            <span>Statistics</span>
          </Link>
          <Link to="/dashboard/teams" className="dash-quick-action">
            <Users size={17} aria-hidden="true" />
            <span>My Teams</span>
          </Link>
          <Link to="/matches/create" className="dash-quick-action">
            <CalendarPlus size={17} aria-hidden="true" />
            <span>Create Match</span>
          </Link>
        </div>
      </section>

      {/* Desktop Welcome & Role-Aware Quick Actions */}
      <div className="dashboard-welcome">
        <div>
          <h1 className="dashboard-welcome__title">Welcome back, {firstName}</h1>
          <p className="dashboard-welcome__sub">
            Role: <strong>{user?.accountRole || 'PLAYER'}</strong> &bull; Your live matches, teams,
            performance stats, and alerts.
          </p>
        </div>

        <div className="dashboard-welcome__actions">
          <Link to="/matches/create" className="btn btn-primary">
            <CalendarPlus size={16} /> Create Match
          </Link>
          <Link to="/dashboard/feed" className="btn btn-secondary">
            <Radio size={16} /> Personalized Feed
          </Link>
          {(isOrganizer || isAdmin) && (
            <Link to="/tournaments/create" className="btn btn-secondary">
              <Trophy size={16} /> New Tournament
            </Link>
          )}
          {isAdmin && (
            <Link to="/admin" className="btn btn-outline-accent">
              <Shield size={16} /> Admin Console
            </Link>
          )}
          <Link to="/dashboard/profile/edit" className="btn btn-secondary">
            <Pencil size={16} /> Edit Profile
          </Link>
        </div>
      </div>

      {apiError && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={18} className="auth-alert__icon" />
          <span>{apiError}</span>
        </div>
      )}

      {loading ? (
        <LoadingSkeleton count={3} />
      ) : (
        <>
          {myLiveMatches.length > 0 && (
            <section className="dash-panel" aria-label="Continue Scoring" style={{ marginBottom: '1.25rem' }}>
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Continue Scoring</h2>
                <span className="match-card__status match-status--live">
                  <span className="match-card__status-dot" aria-hidden="true" />
                  {myLiveMatches.length} Live
                </span>
              </div>
              <div className="request-list">
                {myLiveMatches.map((m) => (
                  <div key={m.matchId} className="request-row">
                    <div className="request-row__info">
                      <span className="request-row__title">
                        {m.team1Name} vs {m.team2Name}
                      </span>
                      <span className="request-row__meta">
                        {m.battingTeamName}: {m.totalRuns}/{m.totalWickets} ({m.oversCompleted} / {m.oversLimit} ov)
                      </span>
                    </div>
                    <Link to={`/matches/${m.matchId}/score`} className="btn btn-sm btn-primary">
                      <Radio size={14} /> Continue Scoring
                    </Link>
                  </div>
                ))}
              </div>
            </section>
          )}

          <div className="stats-grid">
            <StatCard label="Favorite Teams" value={favoriteTeams.length} note="Followed clubs" icon={Shield} />
            <StatCard label="Favorite Players" value={favoritePlayers.length} note="Tracked athletes" icon={User} />
            <StatCard label="Followed Tournaments" value={followedTournaments.length} note="Active leagues" icon={Trophy} />
            <StatCard label="Live Matches" value={liveMatches.length} note="In progress now" icon={Radio} />
            <StatCard label="My Posts" value={myPostsCount} note="Community updates" icon={MessageSquare} />
          </div>

          {/* My Player Profile & Performance Overview */}
          <section className="dash-panel" aria-label="My Player Profile & Performance Overview">
            <div className="dash-panel__header">
              <h2 className="dash-panel__title">My Player Profile &amp; Performance Overview</h2>
              <Link to="/dashboard/statistics" className="auth-link">Full Analytics</Link>
            </div>
            {myPlayer ? (
              <div className="request-list">
                <div className="request-row">
                  <div className="request-row__info">
                    <Link to={`/players/${myPlayer.id}`} className="request-row__title">
                      {myPlayer.fullName}
                    </Link>
                    <span className="request-row__meta">
                      {myPlayer.playingRole || 'Player'}
                      {myPlayer.currentTeamName ? ` • ${myPlayer.currentTeamName}` : ' • Free Agent'}
                    </span>
                  </div>
                  <div className="request-row__actions">
                    <span className="dash-badge">
                      Matches: {myStats?.batting?.matchesPlayed ?? 0}
                    </span>
                    <span className="dash-badge dash-badge--neutral">
                      Runs: {myStats?.batting?.totalRuns ?? 0} (SR {myStats?.batting?.strikeRate ?? '0.00'})
                    </span>
                    <span className="dash-badge dash-badge--neutral">
                      Wickets: {myStats?.bowling?.wickets ?? 0}
                    </span>
                  </div>
                </div>
              </div>
            ) : (
              <EmptyState
                icon={User}
                title="Player card not linked yet"
                reason="Create your CricketHub player profile so captains can add you to squads and track your stats."
                primaryAction={{ label: 'Set Up Player Profile', to: '/players' }}
                secondaryAction={{ label: 'Account Profile', to: '/dashboard/profile' }}
              />
            )}
          </section>

          <div className="dashboard-grid">
            {/* My Matches */}
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">My Matches</h2>
                <Link to="/matches" className="auth-link">Match Center</Link>
              </div>
              {myMatches.length === 0 ? (
                <p className="team-card__summary">No personal or club matches scheduled yet.</p>
              ) : (
                <div className="request-list">
                  {myMatches.map((m) => (
                    <div key={m.id} className="request-row">
                      <div className="request-row__info">
                        <Link to={m.status === 'LIVE' ? `/matches/${m.id}/live` : `/matches/${m.id}`} className="request-row__title">
                          {m.team1Name} vs {m.team2Name}
                        </Link>
                        <span className="request-row__meta">
                          {m.matchDate} &bull; {m.venue}
                        </span>
                      </div>
                      <span className="dash-badge">{m.status}</span>
                    </div>
                  ))}
                </div>
              )}
            </section>

            {/* Live Match Updates */}
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Live Match Updates</h2>
                <Link to="/matches" className="auth-link">All Matches</Link>
              </div>
              {liveMatches.length === 0 ? (
                <p className="team-card__summary">No live matches right now.</p>
              ) : (
                <div className="request-list">
                  {liveMatches.map((m) => (
                    <div key={m.id} className="request-row">
                      <div className="request-row__info">
                        <Link to={`/matches/${m.id}/live`} className="request-row__title">
                          {m.team1Name} vs {m.team2Name}
                        </Link>
                        <span className="request-row__meta">{m.format} &bull; {m.venue}</span>
                      </div>
                      <Link to={`/matches/${m.id}/live`} className="btn btn-sm btn-primary">
                        Live Score
                      </Link>
                    </div>
                  ))}
                </div>
              )}
            </section>

            {/* Upcoming Matches */}
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Upcoming Matches</h2>
                <Link to="/dashboard/feed" className="auth-link">View Feed</Link>
              </div>
              {upcomingMatches.length === 0 ? (
                <p className="team-card__summary">No upcoming matches scheduled for your followed teams.</p>
              ) : (
                <div className="request-list">
                  {upcomingMatches.map((m) => (
                    <div key={m.id} className="request-row">
                      <div className="request-row__info">
                        <Link to={`/matches/${m.id}`} className="request-row__title">
                          {m.team1Name} vs {m.team2Name}
                        </Link>
                        <span className="request-row__meta">
                          <Calendar size={12} /> {m.matchDate} {m.matchTime} &bull; {m.venue}
                        </span>
                      </div>
                      <span className="dash-badge dash-badge--neutral">{m.format}</span>
                    </div>
                  ))}
                </div>
              )}
            </section>

            {/* My Teams */}
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">My Teams</h2>
                <Link to="/dashboard/teams" className="auth-link">Manage Teams</Link>
              </div>
              {favoriteTeams.length === 0 && !myPlayer?.currentTeamName ? (
                <p className="team-card__summary">
                  Join a club or follow teams to see your squad summary here.
                </p>
              ) : (
                <div className="request-list">
                  {myPlayer?.currentTeamName && (
                    <div className="request-row">
                      <div className="request-row__info">
                        <span className="request-row__title">{myPlayer.currentTeamName}</span>
                        <span className="request-row__meta">Current Squad</span>
                      </div>
                      <Link to="/dashboard/teams" className="btn btn-sm btn-secondary">View</Link>
                    </div>
                  )}
                  {favoriteTeams.slice(0, 4).map((t) => (
                    <div key={t.id} className="request-row">
                      <div className="request-row__info">
                        <Link to={`/teams/${t.id}`} className="request-row__title">{t.name}</Link>
                        <span className="request-row__meta">{t.location || t.country} &bull; {t.format}</span>
                      </div>
                      <span className="dash-badge dash-badge--neutral">{t.shortCode}</span>
                    </div>
                  ))}
                </div>
              )}
            </section>

            {/* Recent Activity */}
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title" style={{ display: 'flex', alignItems: 'center', gap: '0.45rem' }}>
                  <History size={17} /> Recent Activity
                </h2>
                <Link to="/dashboard/activity" className="auth-link">Full History</Link>
              </div>
              {recentActivity.length === 0 && recentResults.length === 0 ? (
                <p className="team-card__summary">No recent activity recorded yet.</p>
              ) : (
                <div className="request-list">
                  {recentActivity.map((act) => (
                    <div key={act.id} className="request-row">
                      <div className="request-row__info">
                        <span className="request-row__title">{act.title || act.entityName}</span>
                        <span className="request-row__meta">{act.activityType || act.entityType}</span>
                      </div>
                      {act.targetPath && (
                        <Link to={act.targetPath} className="btn btn-sm btn-secondary">Open</Link>
                      )}
                    </div>
                  ))}
                  {recentActivity.length === 0 &&
                    recentResults.slice(0, 4).map((m) => (
                      <div key={m.id} className="request-row">
                        <div className="request-row__info">
                          <Link to={`/matches/${m.id}`} className="request-row__title">
                            {m.team1Name} vs {m.team2Name}
                          </Link>
                          <span className="request-row__meta">{m.resultSummary || 'Completed'}</span>
                        </div>
                        <span className="dash-badge">{m.format}</span>
                      </div>
                    ))}
                </div>
              )}
            </section>

            {/* Notifications Summary */}
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title" style={{ display: 'flex', alignItems: 'center', gap: '0.45rem' }}>
                  <Bell size={17} /> Notifications Summary
                </h2>
                <Link to="/notifications" className="auth-link">View All</Link>
              </div>
              {latestNotifications.length === 0 ? (
                <p className="team-card__summary">No notifications yet.</p>
              ) : (
                <div className="request-list">
                  {latestNotifications.map((n) => (
                    <div key={n.id} className="request-row">
                      <div className="request-row__info">
                        <span className="request-row__title">{n.title}</span>
                        <span className="request-row__meta">{n.message || n.description}</span>
                      </div>
                      {!n.read && <span className="dash-badge">New</span>}
                    </div>
                  ))}
                </div>
              )}
            </section>

            {/* Followed Tournaments */}
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title">Followed Tournaments</h2>
                <Link to="/dashboard/favorites/tournaments" className="auth-link">Manage</Link>
              </div>
              {followedTournaments.length === 0 ? (
                <p className="team-card__summary">Follow tournaments to see them here.</p>
              ) : (
                <div className="request-list">
                  {followedTournaments.map((t) => (
                    <div key={t.id} className="request-row">
                      <div className="request-row__info">
                        <Link to={`/tournaments/${t.id}`} className="request-row__title">
                          {t.name}
                        </Link>
                        <span className="request-row__meta">{t.format} &bull; {t.status}</span>
                      </div>
                      <span className="dash-badge dash-badge--neutral">{t.season || 'Current'}</span>
                    </div>
                  ))}
                </div>
              )}
            </section>
          </div>
        </>
      )}
    </>
  );
}
