import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AlertCircle, ArrowLeft, CalendarPlus, X } from 'lucide-react';
import SectionTitle from '../../components/SectionTitle';
import FormInput from '../../components/FormInput';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { useAuth } from '../../context/AuthContext';
import { MATCH_FORMATS } from '../../utils/cricketConstants';
import { fetchTeams } from '../../services/api/teamsApi';
import { fetchTournaments } from '../../services/api/tournamentsApi';
import { createMatchApi } from '../../services/api/matchesApi';
import '../../styles/profile.css';

const FORMAT_DEFAULT_OVERS = { T10: 10, 'Turf 10': 10, T20: 20, ODI: 50, Test: 50 };

export default function CreateMatch() {
  const { isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const [teams, setTeams] = useState([]);
  const [tournaments, setTournaments] = useState([]);
  const [loadingInit, setLoadingInit] = useState(true);

  const [formValues, setFormValues] = useState({
    matchTitle: '',
    tournamentId: '',
    team1Id: '',
    team2Id: '',
    matchType: 'Club / Friendly',
    matchDate: '',
    matchTime: '18:30',
    venue: '',
    format: 'T20',
    overs: '20',
    tossWinner: '',
    tossDecision: 'BAT',
    officials: '',
    description: '',
  });
  const [submitError, setSubmitError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    Promise.allSettled([fetchTeams({ size: 50 }), fetchTournaments({ size: 50 })])
      .then(([teamsRes, tourRes]) => {
        setTeams(teamsRes.status === 'fulfilled' ? teamsRes.value?.items || [] : []);
        setTournaments(tourRes.status === 'fulfilled' ? tourRes.value?.items || [] : []);
      })
      .finally(() => setLoadingInit(false));
  }, []);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setFormValues((prev) => {
      const next = { ...prev, [name]: value };
      if (name === 'format' && FORMAT_DEFAULT_OVERS[value]) {
        next.overs = String(FORMAT_DEFAULT_OVERS[value]);
      }
      if (name === 'tournamentId' && value) {
        next.matchType = 'Tournament Fixture';
      }
      return next;
    });
    setSubmitError('');
  };

  const selectedTeam1 = teams.find((t) => String(t.id) === String(formValues.team1Id));
  const selectedTeam2 = teams.find((t) => String(t.id) === String(formValues.team2Id));

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (submitting) return;
    setSubmitError('');
    if (!formValues.team1Id || !formValues.team2Id) {
      setSubmitError('Please select both Team A and Team B.');
      return;
    }
    if (formValues.team1Id === formValues.team2Id) {
      setSubmitError('Team A and Team B cannot be the same team.');
      return;
    }
    if (!formValues.matchDate || !formValues.venue.trim()) {
      setSubmitError('Match date and venue are required.');
      return;
    }
    const dateMatch = /^(\d{4})-(\d{2})-(\d{2})$/.exec(formValues.matchDate);
    const matchYear = dateMatch ? Number(dateMatch[1]) : 0;
    if (!dateMatch || matchYear < 2020 || matchYear > 2100) {
      setSubmitError('Match date year must be 4 digits between 2020 and 2100.');
      return;
    }
    const oversNum = Number(formValues.overs);
    if (!oversNum || oversNum < 1 || oversNum > 50) {
      setSubmitError('Overs per innings must be between 1 and 50.');
      return;
    }

    const noteParts = [];
    if (formValues.matchType) noteParts.push(`Type: ${formValues.matchType}`);
    if (formValues.officials.trim()) noteParts.push(`Officials: ${formValues.officials.trim()}`);
    if (formValues.description.trim()) noteParts.push(formValues.description.trim());

    const autoTitle =
      formValues.matchTitle.trim() ||
      (selectedTeam1 && selectedTeam2
        ? `${selectedTeam1.name} vs ${selectedTeam2.name}`
        : undefined);

    setSubmitting(true);
    try {
      const created = await createMatchApi({
        matchTitle: autoTitle,
        tournamentId: formValues.tournamentId ? Number(formValues.tournamentId) : null,
        team1Id: Number(formValues.team1Id),
        team2Id: Number(formValues.team2Id),
        format: formValues.format,
        overs: oversNum,
        matchDate: formValues.matchDate,
        matchTime: formValues.matchTime.trim() || '18:30',
        venue: formValues.venue.trim(),
        tossWinner: formValues.tossWinner || null,
        tossDecision: formValues.tossWinner ? formValues.tossDecision : null,
        description: noteParts.length > 0 ? noteParts.join(' | ') : null,
      });
      navigate(`/matches/${created.id}`);
    } catch (err) {
      setSubmitError(err.normalizedMessage || 'Failed to schedule match.');
    } finally {
      setSubmitting(false);
    }
  };

  if (!isAuthenticated) {
    return (
      <section className="section">
        <div className="container" style={{ maxWidth: '640px' }}>
          <div className="dash-panel">
            <h1 className="dash-panel__title">Sign In Required</h1>
            <p className="team-card__summary">
              Please sign in to your CricketHub account to create and schedule a match.
            </p>
            <div style={{ marginTop: '1rem', display: 'flex', gap: '0.75rem', flexWrap: 'wrap' }}>
              <Link to="/login" className="btn btn-primary">
                Sign In to Create Match
              </Link>
              <Link to="/matches" className="btn btn-secondary">
                <ArrowLeft size={16} /> Back to Matches
              </Link>
            </div>
          </div>
        </div>
      </section>
    );
  }

  return (
    <>
      <section className="page-header">
        <div className="container">
          <SectionTitle
            eyebrow="Match Center"
            title="Create Match"
            subtitle="Set up a structured fixture, assign teams, configure overs, and manage Playing XIs."
            action={
              <Link to="/matches" className="btn btn-secondary">
                <ArrowLeft size={16} /> Back to Match Centre
              </Link>
            }
          />
        </div>
      </section>

      <section className="section">
        <div className="container" style={{ maxWidth: '860px' }}>
          {loadingInit ? (
            <LoadingSkeleton count={2} />
          ) : (
            <form onSubmit={handleSubmit} className="dash-panel" noValidate>
              {submitError && (
                <div className="auth-alert auth-alert--error" role="alert">
                  <AlertCircle size={18} className="auth-alert__icon" />
                  <span>{submitError}</span>
                </div>
              )}

              <h2 className="dash-panel__title" style={{ marginBottom: '1rem' }}>
                1. Match Identity &amp; Teams
              </h2>
              <div className="form-grid-2">
                <FormInput
                  id="match-title"
                  name="matchTitle"
                  label="Match Title"
                  placeholder="e.g., Sunday Floodlit T20 Clash"
                  value={formValues.matchTitle}
                  onChange={handleChange}
                />

                <div className="form-field">
                  <label htmlFor="match-tournament" className="form-field__label">
                    Tournament (Optional)
                  </label>
                  <select
                    id="match-tournament"
                    name="tournamentId"
                    className="form-field__select"
                    value={formValues.tournamentId}
                    onChange={handleChange}
                  >
                    <option value="">Standalone / Friendly Match</option>
                    {tournaments.map((tr) => (
                      <option key={tr.id} value={tr.id}>
                        {tr.name} ({tr.format})
                      </option>
                    ))}
                  </select>
                </div>

                <div className="form-field">
                  <label htmlFor="match-team1" className="form-field__label">
                    Team A <span className="form-required">*</span>
                  </label>
                  <select
                    id="match-team1"
                    name="team1Id"
                    className="form-field__select"
                    value={formValues.team1Id}
                    onChange={handleChange}
                    required
                  >
                    <option value="">Select Team A</option>
                    {teams.map((t) => (
                      <option key={t.id} value={t.id}>
                        {t.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="form-field">
                  <label htmlFor="match-team2" className="form-field__label">
                    Team B <span className="form-required">*</span>
                  </label>
                  <select
                    id="match-team2"
                    name="team2Id"
                    className="form-field__select"
                    value={formValues.team2Id}
                    onChange={handleChange}
                    required
                  >
                    <option value="">Select Team B</option>
                    {teams.map((t) => (
                      <option
                        key={t.id}
                        value={t.id}
                        disabled={String(t.id) === String(formValues.team1Id)}
                      >
                        {t.name}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <h2 className="dash-panel__title" style={{ margin: '1.65rem 0 1rem' }}>
                2. Format, Schedule &amp; Venue
              </h2>
              <div className="form-grid-2">
                <div className="form-field">
                  <label htmlFor="match-format" className="form-field__label">
                    Match Format <span className="form-required">*</span>
                  </label>
                  <select
                    id="match-format"
                    name="format"
                    className="form-field__select"
                    value={formValues.format}
                    onChange={handleChange}
                  >
                    {MATCH_FORMATS.map((fmt) => (
                      <option key={fmt} value={fmt}>
                        {fmt}
                      </option>
                    ))}
                  </select>
                </div>

                <FormInput
                  id="match-overs"
                  name="overs"
                  type="number"
                  label="Overs per Innings"
                  value={formValues.overs}
                  onChange={handleChange}
                  required
                />

                <FormInput
                  id="match-date"
                  name="matchDate"
                  type="date"
                  label="Match Date"
                  value={formValues.matchDate}
                  onChange={handleChange}
                  min="2020-01-01"
                  max="2100-12-31"
                  required
                />

                <FormInput
                  id="match-time"
                  name="matchTime"
                  label="Start Time (24h)"
                  placeholder="18:30"
                  value={formValues.matchTime}
                  onChange={handleChange}
                  required
                />

                <FormInput
                  id="match-venue"
                  name="venue"
                  label="Venue / Ground"
                  placeholder="e.g., Chepauk Turf, Chennai"
                  value={formValues.venue}
                  onChange={handleChange}
                  required
                />

                <div className="form-field">
                  <label htmlFor="match-type" className="form-field__label">
                    Match Type
                  </label>
                  <select
                    id="match-type"
                    name="matchType"
                    className="form-field__select"
                    value={formValues.matchType}
                    onChange={handleChange}
                  >
                    <option value="Club / Friendly">Club / Friendly</option>
                    <option value="Tournament Fixture">Tournament Fixture</option>
                    <option value="Practice / Scrimmage">Practice / Scrimmage</option>
                  </select>
                </div>
              </div>

              <h2 className="dash-panel__title" style={{ margin: '1.65rem 0 1rem' }}>
                3. Toss &amp; Officials (Optional)
              </h2>
              <div className="form-grid-2">
                <div className="form-field">
                  <label htmlFor="match-toss-winner" className="form-field__label">
                    Toss Winner
                  </label>
                  <select
                    id="match-toss-winner"
                    name="tossWinner"
                    className="form-field__select"
                    value={formValues.tossWinner}
                    onChange={handleChange}
                  >
                    <option value="">Pending / Decide at Ground</option>
                    {selectedTeam1 && (
                      <option value={selectedTeam1.name}>{selectedTeam1.name}</option>
                    )}
                    {selectedTeam2 && (
                      <option value={selectedTeam2.name}>{selectedTeam2.name}</option>
                    )}
                  </select>
                </div>

                <div className="form-field">
                  <label htmlFor="match-toss-decision" className="form-field__label">
                    Toss Decision
                  </label>
                  <select
                    id="match-toss-decision"
                    name="tossDecision"
                    className="form-field__select"
                    value={formValues.tossDecision}
                    onChange={handleChange}
                    disabled={!formValues.tossWinner}
                  >
                    <option value="BAT">Bat First</option>
                    <option value="BOWL">Bowl First</option>
                  </select>
                </div>

                <FormInput
                  id="match-officials"
                  name="officials"
                  label="Umpire / Scorer Assignment (Optional)"
                  placeholder="e.g., Umpire: R. Verma, Scorer: K. Patel"
                  value={formValues.officials}
                  onChange={handleChange}
                />
              </div>

              <div className="form-field" style={{ marginTop: '1rem' }}>
                <label htmlFor="match-desc" className="form-field__label">
                  Match Notes (Optional)
                </label>
                <textarea
                  id="match-desc"
                  name="description"
                  rows={3}
                  className="form-field__textarea"
                  placeholder="Ball type, reporting time, or ground rules..."
                  value={formValues.description}
                  onChange={handleChange}
                />
              </div>

              <div style={{ display: 'flex', gap: '0.75rem', marginTop: '1.35rem', flexWrap: 'wrap' }}>
                <button type="submit" className="btn btn-primary btn-lg" disabled={submitting}>
                  <CalendarPlus size={18} /> {submitting ? 'Scheduling...' : 'Create Match'}
                </button>
                <Link to="/matches" className="btn btn-ghost">
                  <X size={16} /> Cancel
                </Link>
              </div>
            </form>
          )}
        </div>
      </section>
    </>
  );
}
