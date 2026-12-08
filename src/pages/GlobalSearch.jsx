import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import {
  AlertCircle,
  ArrowUpRight,
  Clock,
  MapPin,
  RotateCcw,
  Search,
  Trash2,
} from 'lucide-react';
import SectionTitle from '../components/SectionTitle';
import LoadingSkeleton from '../components/LoadingSkeleton';
import { fetchPlayers } from '../services/api/playersApi';
import { fetchTeams } from '../services/api/teamsApi';
import { fetchMatches } from '../services/api/matchesApi';
import { fetchTournaments } from '../services/api/tournamentsApi';
import '../styles/home.css';
import '../styles/matches.css';
import '../styles/notifications.css';

const SEARCH_CATEGORIES = ['All', 'Players', 'Teams', 'Matches', 'Tournaments'];
const SEARCH_HISTORY_KEY = 'crickethub_ui_search_history';

function getSearchHistory() {
  try {
    const raw = localStorage.getItem(SEARCH_HISTORY_KEY);
    return raw ? JSON.parse(raw) : [];
  } catch {
    return [];
  }
}

function addSearchHistory(term) {
  const clean = String(term || '').trim();
  if (!clean) return getSearchHistory();
  const next = [clean, ...getSearchHistory().filter((t) => t !== clean)].slice(0, 6);
  try {
    localStorage.setItem(SEARCH_HISTORY_KEY, JSON.stringify(next));
  } catch {
    // Ignore storage errors
  }
  return next;
}

function clearSearchHistory() {
  try {
    localStorage.removeItem(SEARCH_HISTORY_KEY);
  } catch {
    // Ignore
  }
  return [];
}

export default function GlobalSearch() {
  const [searchParams, setSearchParams] = useSearchParams();
  const initialQuery = searchParams.get('q') || '';
  const initialCategory = searchParams.get('category');

  const [query, setQuery] = useState(initialQuery);
  const [category, setCategory] = useState(
    SEARCH_CATEGORIES.includes(initialCategory) ? initialCategory : 'All'
  );
  const [history, setHistory] = useState(() => getSearchHistory());
  const [results, setResults] = useState([]);
  const [isSearching, setIsSearching] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    const timer = setTimeout(async () => {
      setIsSearching(true);
      setError('');

      const q = query.trim() || undefined;
      try {
        const requests = [];
        if (category === 'All' || category === 'Players') {
          requests.push(
            fetchPlayers({ search: q, size: 12 }).then((res) =>
              (res?.items || []).map((p) => ({
                id: `player-${p.id}`,
                category: 'Players',
                title: p.fullName,
                subtitle: `${p.playingRole}${p.currentTeamName ? ` • ${p.currentTeamName}` : ''}`,
                location: p.nationality || '',
                link: `/players/${p.id}`,
              }))
            )
          );
        }
        if (category === 'All' || category === 'Teams') {
          requests.push(
            fetchTeams({ search: q, size: 12 }).then((res) =>
              (res?.items || []).map((t) => ({
                id: `team-${t.id}`,
                category: 'Teams',
                title: t.name,
                subtitle: `${t.format} • ${t.shortCode}`,
                location: t.location || '',
                link: `/teams/${t.id}`,
              }))
            )
          );
        }
        if (category === 'All' || category === 'Matches') {
          requests.push(
            fetchMatches({ search: q, size: 12 }).then((res) =>
              (res?.items || []).map((m) => ({
                id: `match-${m.id}`,
                category: 'Matches',
                title: m.matchTitle || `${m.team1Name} vs ${m.team2Name}`,
                subtitle: `${m.format} • ${m.status}`,
                location: m.venue || '',
                link: `/matches/${m.id}`,
              }))
            )
          );
        }
        if (category === 'All' || category === 'Tournaments') {
          requests.push(
            fetchTournaments({ search: q, size: 12 }).then((res) =>
              (res?.items || []).map((t) => ({
                id: `tour-${t.id}`,
                category: 'Tournaments',
                title: t.name,
                subtitle: `${t.tournamentType} • ${t.format}`,
                location: t.location || '',
                link: `/tournaments/${t.id}`,
              }))
            )
          );
        }

        const settled = await Promise.allSettled(requests);
        if (!active) return;

        const allRejected = settled.every((r) => r.status === 'rejected');
        if (allRejected) {
          setError(
            'Unable to reach search APIs. Ensure the CricketHub backend is running.'
          );
          setResults([]);
        } else {
          const combined = settled
            .filter((r) => r.status === 'fulfilled')
            .flatMap((r) => r.value);
          setResults(combined);
        }
      } finally {
        if (active) setIsSearching(false);
      }
    }, 300);

    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [query, category]);

  const handleSubmit = (e) => {
    e.preventDefault();
    const next = {};
    if (query.trim()) {
      setHistory(addSearchHistory(query));
      next.q = query.trim();
    }
    if (category && category !== 'All') {
      next.category = category;
    }
    setSearchParams(next);
  };

  const handleClearFilters = () => {
    setQuery('');
    setCategory('All');
    setSearchParams({});
  };

  return (
    <>
      <section className="page-header">
        <div className="container">
          <SectionTitle
            eyebrow="Unified Discovery"
            title="Global Search"
            subtitle="Search across CricketHub players, teams, matches, and tournaments."
          />
        </div>
      </section>

      <section className="section">
        <div className="container">
          <form className="teams-toolbar" onSubmit={handleSubmit} role="search">
            <div className="teams-filter-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(175px, 1fr))' }}>
              <div className="teams-search-wrap">
                <Search size={17} className="teams-search-icon" aria-hidden="true" />
                <input
                  type="search"
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  placeholder="Search players, teams, matches, or tournaments..."
                  aria-label="Global search input"
                  className="teams-search-input"
                />
              </div>

              <button type="submit" className="btn btn-primary">
                Search
              </button>

              {(query.trim() || category !== 'All') && (
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={handleClearFilters}
                >
                  <RotateCcw size={15} /> Clear
                </button>
              )}
            </div>

            <div className="matches-category-tabs" style={{ marginBottom: 0 }}>
              {SEARCH_CATEGORIES.map((cat) => (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setCategory(cat)}
                  className={`match-cat-btn ${
                    category === cat ? 'match-cat-btn--active' : ''
                  }`}
                >
                  {cat}
                </button>
              ))}
            </div>

            {history.length > 0 && (
              <div className="search-history-bar">
                <span className="teams-toolbar__meta">
                  <Clock size={13} style={{ display: 'inline', verticalAlign: '-2px' }} /> Recent:
                </span>
                {history.map((term) => (
                  <button
                    key={term}
                    type="button"
                    className="search-history-chip"
                    onClick={() => setQuery(term)}
                  >
                    {term}
                  </button>
                ))}
                <button
                  type="button"
                  className="btn btn-ghost"
                  onClick={() => setHistory(clearSearchHistory())}
                  style={{ padding: '0.25rem 0.6rem', fontSize: '0.78rem' }}
                >
                  <Trash2 size={13} /> Clear History
                </button>
              </div>
            )}
          </form>

          {error && (
            <div className="auth-alert auth-alert--error" role="alert">
              <AlertCircle size={18} className="auth-alert__icon" />
              <span>{error}</span>
            </div>
          )}

          {isSearching ? (
            <LoadingSkeleton count={4} />
          ) : results.length === 0 ? (
            <div className="empty-state">
              <div className="empty-state__icon">
                <Search size={26} />
              </div>
              <h2 className="empty-state__title">No results found</h2>
              <p className="empty-state__desc">
                No matching players, teams, matches, or tournaments were returned.
              </p>
              <button
                type="button"
                className="btn btn-primary"
                onClick={handleClearFilters}
              >
                <RotateCcw size={16} /> Clear Search
              </button>
            </div>
          ) : (
            <div className="search-results-grid">
              {results.map((item) => (
                <article key={item.id} className="search-result-card">
                  <div>
                    <span className="dash-badge" style={{ marginBottom: '0.5rem' }}>
                      {item.category}
                    </span>
                    <h2 className="member-card__name" style={{ fontSize: '1.05rem' }}>
                      {item.title}
                    </h2>
                    <p className="member-card__role" style={{ marginTop: '0.2rem' }}>
                      {item.subtitle}
                    </p>
                    {item.location && (
                      <p className="member-card__role" style={{ marginTop: '0.25rem' }}>
                        <MapPin size={12} style={{ display: 'inline', verticalAlign: '-1px' }} />{' '}
                        {item.location}
                      </p>
                    )}
                  </div>

                  <Link to={item.link} className="btn btn-outline-accent">
                    Open <ArrowUpRight size={15} />
                  </Link>
                </article>
              ))}
            </div>
          )}
        </div>
      </section>
    </>
  );
}
