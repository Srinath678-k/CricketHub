import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, Shield, Trash2, Users } from 'lucide-react';
import EmptyState from '../../components/EmptyState';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import {
  cancelJoinRequestApi,
  fetchMyJoinRequestsApi,
} from '../../services/api/joinRequestsApi';
import { fetchFollowingApi } from '../../services/api/notificationsApi';
import '../../styles/dashboard.css';

export default function MyTeams() {
  const [requests, setRequests] = useState([]);
  const [followedTeams, setFollowedTeams] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    setLoading(true);
    Promise.all([
      fetchMyJoinRequestsApi().catch(() => []),
      fetchFollowingApi().catch(() => ({ teams: [] })),
    ])
      .then(([reqData, followData]) => {
        if (!active) return;
        setRequests(Array.isArray(reqData) ? reqData : []);
        setFollowedTeams(followData?.teams || []);
      })
      .catch((err) => {
        if (active) setError(err.normalizedMessage || 'Unable to load your teams.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleCancel = async (reqId) => {
    try {
      await cancelJoinRequestApi(reqId);
      setRequests((prev) => prev.filter((r) => r.id !== reqId));
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to cancel request.');
    }
  };

  if (loading) {
    return <LoadingSkeleton count={3} />;
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
      {error && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={18} className="auth-alert__icon" />
          <span>{error}</span>
        </div>
      )}

      <div className="dash-panel">
        <div className="dash-panel__header">
          <h2 className="dash-panel__title">Followed &amp; Managed Clubs</h2>
          <Link to="/teams/create" className="btn btn-sm btn-primary">
            Create Team
          </Link>
        </div>

        {followedTeams.length === 0 ? (
          <EmptyState
            icon={Shield}
            title="No clubs linked yet"
            reason="Create your own club or explore teams in your city to join a squad."
            primaryAction={{ label: 'Create a Team', to: '/teams/create' }}
            secondaryAction={{ label: 'Explore Teams', to: '/teams' }}
          />
        ) : (
          <div className="request-list">
            {followedTeams.map((t) => (
              <div key={t.id} className="request-row">
                <div className="request-row__info">
                  <Link to={`/teams/${t.id}`} className="request-row__title">
                    {t.name} ({t.shortName})
                  </Link>
                  <span className="request-row__meta">{t.city}</span>
                </div>
                <Link to={`/teams/${t.id}`} className="btn btn-sm btn-secondary">
                  Open Club
                </Link>
              </div>
            ))}
          </div>
        )}
      </div>

      <div className="dash-panel">
        <div className="dash-panel__header">
          <h2 className="dash-panel__title">My Join Requests ({requests.length})</h2>
        </div>

        {requests.length === 0 ? (
          <EmptyState
            icon={Users}
            title="No join requests"
            reason="Browse local teams and send a join request to get on a squad."
            primaryAction={{ label: 'Explore Teams', to: '/teams' }}
          />
        ) : (
          <div className="request-list">
            {requests.map((r) => (
              <div key={r.id} className="request-row">
                <div className="request-row__info">
                  <Link to={`/teams/${r.teamId}`} className="request-row__title">
                    {r.teamName}
                  </Link>
                  <span className="request-row__meta">
                    Role: {r.preferredRole} &bull; Status: {r.status}
                  </span>
                </div>
                {r.status === 'PENDING' ? (
                  <button
                    type="button"
                    className="btn btn-sm btn-ghost"
                    onClick={() => handleCancel(r.id)}
                  >
                    <Trash2 size={14} /> Cancel
                  </button>
                ) : (
                  <span className="dash-badge dash-badge--neutral">{r.status}</span>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
