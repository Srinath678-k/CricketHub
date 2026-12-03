import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, Plus, RotateCcw, Search, Users } from 'lucide-react';
import SectionTitle from '../../components/SectionTitle';
import TeamCard from '../../components/TeamCard';
import EmptyState from '../../components/EmptyState';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { useAuth } from '../../context/AuthContext';
import { TEAM_FORMATS } from '../../utils/cricketConstants';
import { fetchTeams } from '../../services/api/teamsApi';
import '../../styles/home.css';
import '../../styles/teams.css';

export default function ExploreTeams() {
  const { isAuthenticated } = useAuth();
  const [teams, setTeams] = useState([]);
  const [totalTeams, setTotalTeams] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [searchQuery, setSearchQuery] = useState('');
  const [countryFilter, setCountryFilter] = useState('');
  const [formatFilter, setFormatFilter] = useState('');

  const loadTeams = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const paged = await fetchTeams({
        search: searchQuery.trim() || undefined,
        country: countryFilter.trim() || undefined,
        format: formatFilter || undefined,
        size: 24,
      });
      setTeams(paged?.items || []);
      setTotalTeams(paged?.totalElements ?? (paged?.items?.length || 0));
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to load teams.');
      setTeams([]);
    } finally {
      setLoading(false);
    }
  }, [searchQuery, countryFilter, formatFilter]);

  useEffect(() => {
    const timer = setTimeout(loadTeams, 250);
    return () => clearTimeout(timer);
  }, [loadTeams]);

  const hasActiveFilters = Boolean(
    searchQuery.trim() || countryFilter.trim() || formatFilter
  );

  const handleClearFilters = () => {
    setSearchQuery('');
    setCountryFilter('');
    setFormatFilter('');
  };

  return (
    <>
      <section className="page-header">
        <div className="container">
          <SectionTitle
            eyebrow="Club Directory"
            title="Explore Cricket Teams"
            subtitle="Discover cricket clubs, inspect squad rosters, and request to join."
            action={
              isAuthenticated ? (
                <Link to="/teams/create" className="btn btn-primary btn-lg">
                  <Plus size={18} /> Create Team
                </Link>
              ) : null
            }
          />
        </div>
      </section>

      <section className="section">
        <div className="container">
          {(totalTeams > 0 || hasActiveFilters) && (
            <div className="teams-toolbar" role="search" aria-label="Search and filter teams">
              <div className="teams-filter-grid" style={{ gridTemplateColumns: '1.8fr 1fr 1fr auto' }}>
                <div className="teams-search-wrap">
                  <Search size={17} className="teams-search-icon" aria-hidden="true" />
                  <input
                    type="search"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="Search by team name or city (e.g., Chennai)..."
                    aria-label="Search by team name"
                    className="teams-search-input"
                  />
                </div>

                <input
                  type="text"
                  value={countryFilter}
                  onChange={(e) => setCountryFilter(e.target.value)}
                  placeholder="Country (e.g., India)..."
                  aria-label="Filter by country"
                  className="teams-filter-select"
                />

                <select
                  value={formatFilter}
                  onChange={(e) => setFormatFilter(e.target.value)}
                  aria-label="Filter by playing format"
                  className="teams-filter-select"
                >
                  <option value="">All Formats</option>
                  {TEAM_FORMATS.map((fmt) => (
                    <option key={fmt} value={fmt}>
                      {fmt}
                    </option>
                  ))}
                </select>

                {hasActiveFilters && (
                  <button
                    type="button"
                    className="btn btn-secondary"
                    onClick={handleClearFilters}
                  >
                    <RotateCcw size={15} /> Clear
                  </button>
                )}
              </div>
            </div>
          )}

          {error && (
            <div className="auth-alert auth-alert--error" role="alert" style={{ justifyContent: 'space-between' }}>
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: '0.5rem' }}>
                <AlertCircle size={18} className="auth-alert__icon" />
                {error}
              </span>
              <button type="button" className="btn btn-sm btn-secondary" onClick={loadTeams}>
                Retry
              </button>
            </div>
          )}

          {loading ? (
            <LoadingSkeleton count={6} />
          ) : teams.length === 0 ? (
            hasActiveFilters ? (
              <EmptyState
                icon={Users}
                title="No matching teams"
                reason="Try adjusting your search or filter criteria."
                primaryAction={{ label: 'Clear Filters', onClick: handleClearFilters }}
              />
            ) : (
              <EmptyState
                icon={Users}
                title="No teams in your area yet"
                reason="Create the first club on CricketHub or browse players looking for a squad."
                primaryAction={{
                  label: 'Create a Team',
                  to: isAuthenticated ? '/teams/create' : '/register',
                }}
                secondaryAction={{ label: 'Browse Players', to: '/players' }}
              />
            )
          ) : (
            <div className="cards-grid">
              {teams.map((team) => (
                <TeamCard key={team.id} team={team} />
              ))}
            </div>
          )}
        </div>
      </section>
    </>
  );
}
