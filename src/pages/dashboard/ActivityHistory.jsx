import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, History, Trash2 } from 'lucide-react';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import {
  clearUserActivityApi,
  fetchUserActivityApi,
} from '../../services/api/userProfileApi';
import '../../styles/dashboard.css';

export default function ActivityHistory() {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    setLoading(true);
    fetchUserActivityApi()
      .then((list) => {
        if (active) setItems(Array.isArray(list) ? list : []);
      })
      .catch((err) => {
        if (active) setError(err.normalizedMessage || 'Unable to load activity history.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleClear = async () => {
    try {
      await clearUserActivityApi();
      setItems([]);
    } catch (err) {
      setError(err.normalizedMessage || 'Failed to clear activity history.');
    }
  };

  if (loading) {
    return <LoadingSkeleton count={3} />;
  }

  return (
    <div className="dash-panel">
      <div className="dash-panel__header">
        <div>
          <h1 className="dash-panel__title" style={{ display: 'flex', alignItems: 'center', gap: '0.45rem' }}>
            <History size={20} /> Recently Viewed Activity
          </h1>
          <p className="team-card__summary">
            Quickly jump back to players, teams, matches, and tournaments you viewed recently.
          </p>
        </div>
        {items.length > 0 && (
          <button type="button" className="btn btn-secondary" onClick={handleClear}>
            <Trash2 size={15} /> Clear History
          </button>
        )}
      </div>

      {error && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={18} className="auth-alert__icon" />
          <span>{error}</span>
        </div>
      )}

      {items.length === 0 ? (
        <div className="empty-state">
          <p className="empty-state__desc">
            No recently viewed players, teams, matches, or tournaments yet.
          </p>
          <Link to="/matches" className="btn btn-primary">
            Explore Matches
          </Link>
        </div>
      ) : (
        <div className="request-list">
          {items.map((item) => (
            <div key={item.id} className="request-row">
              <div className="request-row__info">
                <Link to={item.targetLink || '/'} className="request-row__title">
                  {item.entityTitle}
                </Link>
                <span className="request-row__meta">
                  {item.entityType} &bull; Viewed {new Date(item.viewedAt).toLocaleString()}
                </span>
              </div>
              <Link to={item.targetLink || '/'} className="btn btn-sm btn-secondary">
                Open
              </Link>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
