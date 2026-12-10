import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, LayoutDashboard, Plus, RotateCcw, Search, Trophy } from 'lucide-react';
import SectionTitle from '../../components/SectionTitle';
import TournamentCard from '../../components/tournaments/TournamentCard';
import EmptyState from '../../components/EmptyState';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { useAuth } from '../../context/AuthContext';
import { TOURNAMENT_FORMATS } from '../../utils/cricketConstants';
import { fetchTournaments } from '../../services/api/tournamentsApi';
import '../../styles/home.css';
import '../../styles/tournaments.css';

export default function Tournaments() {
  const { isAuthenticated } = useAuth();
  const [tournaments, setTournaments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [searchQuery, setSearchQuery] = useState('');
  const [formatFilter, setFormatFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  useEffect(() => {
    let active = true;
    const timer = setTimeout(async () => {
      setLoading(true);
      setError('');
      try {
        const paged = await fetchTournaments({
          search: searchQuery.trim() || undefined,
          format: formatFilter || undefined,
          status: statusFilter || undefined,
          size: 24,
        });
        const items = (paged?.items || []).map((t) => ({
          ...t,
          type: t.tournamentType,
          shortCode: t.shortCode || t.name?.slice(0, 3).toUpperCase() || 'TRN',
        }));
        if (active) setTournaments(items);
      } catch (err) {
        if (active) {
          setError(err.normalizedMessage || 'Failed to load tournaments from backend.');
          setTournaments([]);
        }
      } finally {
        if (active) setLoading(false);
      }
    }, 250);

    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [searchQuery, formatFilter, statusFilter]);

  const hasActiveFilters = Boolean(searchQuery.trim() || formatFilter || statusFilter);

  return (
    <>
      <section className="page-header">
        <div className="container">
          <SectionTitle
            eyebrow="Competitions & Leagues"
            title="Explore Tournaments"
            subtitle="Discover cricket leagues, knockout cups, and regional tournaments."
            action={
              <div style={{ display: 'flex', gap: '0.75rem', flexWrap: 'wrap' }}>
                <Link to="/tournaments/dashboard" className="btn btn-secondary">
                  <LayoutDashboard size={17} />
                  Organizer Dashboard
                </Link>
                {isAuthenticated ? (
                  <Link to="/tournaments/create" className="btn btn-primary">
                    <Plus size={17} />
                    Create Tournament
                  </Link>
                ) : (
                  <Link to="/login" className="btn btn-secondary">
                    Login or try demo to create a tournament
                  </Link>
                )}
              </div>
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
                  placeholder="Search tournament name or location..."
                  aria-label="Search tournaments"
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
                {TOURNAMENT_FORMATS.map((fmt) => (
                  <option key={fmt} value={fmt}>
                    {fmt}
                  </option>
                ))}
              </select>

              <select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                aria-label="Filter by status"
                className="teams-filter-select"
              >
                <option value="">All Statuses</option>
                <option value="Upcoming">Upcoming</option>
                <option value="Ongoing">Ongoing</option>
                <option value="Completed">Completed</option>
              </select>

              {hasActiveFilters && (
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => {
                    setSearchQuery('');
                    setFormatFilter('');
                    setStatusFilter('');
                  }}
                >
                  <RotateCcw size={15} /> Clear
                </button>
              )}
            </div>
          </div>

          {error && (
            <div className="auth-alert auth-alert--error" role="alert">
              <AlertCircle size={18} className="auth-alert__icon" />
              <span>{error}</span>
            </div>
          )}

          {loading ? (
            <LoadingSkeleton count={6} />
          ) : tournaments.length === 0 ? (
            <EmptyState
              icon={Trophy}
              title={hasActiveFilters ? 'No matching tournaments' : 'No tournaments yet'}
              reason={
                hasActiveFilters
                  ? 'Try adjusting your search or format filters.'
                  : 'Organize a league, knockout cup, or group-stage tournament on CricketHub.'
              }
              primaryAction={
                hasActiveFilters
                  ? { label: 'Clear Filters', onClick: () => { setSearchQuery(''); setFormatFilter(''); setStatusFilter(''); } }
                  : {
                      label: isAuthenticated
                        ? 'Create Tournament'
                        : 'Login or try demo to create a tournament',
                      to: isAuthenticated ? '/tournaments/create' : '/login',
                    }
              }
            />
          ) : (
            <div className="cards-grid">
              {tournaments.map((tournament) => (
                <TournamentCard key={tournament.id} tournament={tournament} />
              ))}
            </div>
          )}
        </div>
      </section>
    </>
  );
}
