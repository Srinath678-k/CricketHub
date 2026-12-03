import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, Plus, Trophy } from 'lucide-react';
import SectionTitle from '../../components/SectionTitle';
import TournamentCard from '../../components/tournaments/TournamentCard';
import EmptyState from '../../components/EmptyState';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { fetchTournaments } from '../../services/api/tournamentsApi';
import '../../styles/tournaments.css';

export default function TournamentDashboard() {
  const [tournaments, setTournaments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    fetchTournaments({ size: 24 })
      .then((res) =>
        setTournaments(
          (res?.items || []).map((t) => ({
            ...t,
            type: t.tournamentType,
            shortCode: t.shortCode || t.name?.slice(0, 3).toUpperCase() || 'TRN',
          }))
        )
      )
      .catch((err) => setError(err.normalizedMessage || 'Unable to load tournaments.'))
      .finally(() => setLoading(false));
  }, []);

  return (
    <>
      <section className="page-header">
        <div className="container">
          <SectionTitle
            eyebrow="Organizer Command Center"
            title="Tournament Dashboard"
            subtitle="Monitor ongoing leagues, upcoming registrations, and tournament progress."
            action={
              <div style={{ display: 'flex', gap: '0.75rem', flexWrap: 'wrap' }}>
                <Link to="/tournaments" className="btn btn-secondary">
                  Browse Tournaments
                </Link>
                <Link to="/tournaments/create" className="btn btn-primary">
                  <Plus size={16} /> Create Tournament
                </Link>
              </div>
            }
          />
        </div>
      </section>

      <section className="section">
        <div className="container">
          {error && (
            <div className="auth-alert auth-alert--error" role="alert">
              <AlertCircle size={18} className="auth-alert__icon" />
              <span>{error}</span>
            </div>
          )}

          {loading ? (
            <LoadingSkeleton count={3} />
          ) : tournaments.length === 0 ? (
            <EmptyState
              icon={Trophy}
              title="No tournaments yet"
              reason="Create your first league or knockout tournament to manage fixtures and standings."
              primaryAction={{ label: 'Create Tournament', to: '/tournaments/create' }}
            />
          ) : (
            <div className="cards-grid">
              {tournaments.map((t) => (
                <TournamentCard key={t.id} tournament={t} />
              ))}
            </div>
          )}
        </div>
      </section>
    </>
  );
}
