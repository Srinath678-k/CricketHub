import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, HeartOff, Shield, Trophy, User } from 'lucide-react';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import {
  fetchFollowingApi,
  unfollowPlayerApi,
  unfollowTeamApi,
} from '../../services/api/notificationsApi';
import { unfollowTournamentApi } from '../../services/api/userProfileApi';
import '../../styles/dashboard.css';

const TABS = [
  { id: 'teams', label: 'Favorite Teams', icon: Shield, browseTo: '/teams' },
  { id: 'players', label: 'Favorite Players', icon: User, browseTo: '/players' },
  { id: 'tournaments', label: 'Favorite Tournaments', icon: Trophy, browseTo: '/tournaments' },
];

export default function Favorites({ initialTab = 'teams' }) {
  const [activeTab, setActiveTab] = useState(initialTab);
  const [following, setFollowing] = useState({ teams: [], players: [], tournaments: [] });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    setActiveTab(initialTab);
  }, [initialTab]);

  useEffect(() => {
    let active = true;
    setLoading(true);
    fetchFollowingApi()
      .then((res) => {
        if (active) setFollowing(res || { teams: [], players: [], tournaments: [] });
      })
      .catch((err) => {
        if (active) setError(err.normalizedMessage || 'Unable to load followed items.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleUnfollowTeam = async (id) => {
    try {
      const updated = await unfollowTeamApi(id);
      setFollowing(updated);
    } catch (err) {
      setError(err.normalizedMessage || 'Failed to unfollow team.');
    }
  };

  const handleUnfollowPlayer = async (id) => {
    try {
      const updated = await unfollowPlayerApi(id);
      setFollowing(updated);
    } catch (err) {
      setError(err.normalizedMessage || 'Failed to unfollow player.');
    }
  };

  const handleUnfollowTournament = async (id) => {
    try {
      const updated = await unfollowTournamentApi(id);
      setFollowing(updated);
    } catch (err) {
      setError(err.normalizedMessage || 'Failed to unfollow tournament.');
    }
  };

  if (loading) {
    return <LoadingSkeleton count={3} />;
  }

  return (
    <div className="dash-panel">
      <div className="dash-panel__header">
        <div>
          <h1 className="dash-panel__title">My Favorites</h1>
          <p className="team-card__summary">
            Manage your followed teams, players, and tournaments for personalized feeds and alerts.
          </p>
        </div>
        <Link to="/dashboard/feed" className="btn btn-secondary">
          Open Cricket Feed
        </Link>
      </div>

      {error && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={18} className="auth-alert__icon" />
          <span>{error}</span>
        </div>
      )}

      <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap', marginBottom: '1rem' }}>
        {TABS.map((tab) => {
          const Icon = tab.icon;
          const count = following[tab.id]?.length || 0;
          return (
            <button
              key={tab.id}
              type="button"
              className={`btn btn-sm ${activeTab === tab.id ? 'btn-primary' : 'btn-secondary'}`}
              onClick={() => setActiveTab(tab.id)}
            >
              <Icon size={15} /> {tab.label} ({count})
            </button>
          );
        })}
      </div>

      {activeTab === 'teams' && (
        <div className="request-list">
          {!following.teams || following.teams.length === 0 ? (
            <div className="empty-state">
              <p className="empty-state__desc">You are not following any teams yet.</p>
              <Link to="/teams" className="btn btn-primary">Explore Teams</Link>
            </div>
          ) : (
            following.teams.map((t) => (
              <div key={t.id} className="request-row">
                <div className="request-row__info">
                  <Link to={`/teams/${t.id}`} className="request-row__title">
                    {t.name} ({t.shortName})
                  </Link>
                  <span className="request-row__meta">{t.city}</span>
                </div>
                <button
                  type="button"
                  className="btn btn-ghost"
                  onClick={() => handleUnfollowTeam(t.id)}
                >
                  <HeartOff size={15} /> Unfollow
                </button>
              </div>
            ))
          )}
        </div>
      )}

      {activeTab === 'players' && (
        <div className="request-list">
          {!following.players || following.players.length === 0 ? (
            <div className="empty-state">
              <p className="empty-state__desc">You are not following any players yet.</p>
              <Link to="/players" className="btn btn-primary">Explore Players</Link>
            </div>
          ) : (
            following.players.map((p) => (
              <div key={p.id} className="request-row">
                <div className="request-row__info">
                  <Link to={`/players/${p.id}`} className="request-row__title">
                    {p.fullName}
                  </Link>
                  <span className="request-row__meta">
                    {p.playingRole} &bull; {p.nationality}
                  </span>
                </div>
                <button
                  type="button"
                  className="btn btn-ghost"
                  onClick={() => handleUnfollowPlayer(p.id)}
                >
                  <HeartOff size={15} /> Unfollow
                </button>
              </div>
            ))
          )}
        </div>
      )}

      {activeTab === 'tournaments' && (
        <div className="request-list">
          {!following.tournaments || following.tournaments.length === 0 ? (
            <div className="empty-state">
              <p className="empty-state__desc">You are not following any tournaments yet.</p>
              <Link to="/tournaments" className="btn btn-primary">Explore Tournaments</Link>
            </div>
          ) : (
            following.tournaments.map((t) => (
              <div key={t.id} className="request-row">
                <div className="request-row__info">
                  <Link to={`/tournaments/${t.id}`} className="request-row__title">
                    {t.name}
                  </Link>
                  <span className="request-row__meta">
                    {t.format} &bull; {t.status} &bull; {t.season || 'Current'}
                  </span>
                </div>
                <button
                  type="button"
                  className="btn btn-ghost"
                  onClick={() => handleUnfollowTournament(t.id)}
                >
                  <HeartOff size={15} /> Unfollow
                </button>
              </div>
            ))
          )}
        </div>
      )}
    </div>
  );
}
