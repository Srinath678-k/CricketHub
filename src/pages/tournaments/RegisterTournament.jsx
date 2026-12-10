import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { AlertCircle, ArrowLeft, CheckCircle2, Trophy, UserPlus } from 'lucide-react';
import SectionTitle from '../../components/SectionTitle';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { fetchTournamentById, updateTournamentApi } from '../../services/api/tournamentsApi';
import { fetchTeams } from '../../services/api/teamsApi';
import '../../styles/tournament-details.css';

export default function RegisterTournament() {
  const { id } = useParams();
  const [tournament, setTournament] = useState(null);
  const [teams, setTeams] = useState([]);
  const [selectedTeamId, setSelectedTeamId] = useState('');
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState({ type: '', message: '' });

  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    Promise.all([fetchTournamentById(id), fetchTeams({ size: 50 })])
      .then(([tourData, teamData]) => {
        setTournament(tourData);
        setTeams(teamData?.items || []);
      })
      .catch((err) => setFeedback({ type: 'error', message: err.normalizedMessage || 'Unable to load tournament.' }))
      .finally(() => setLoading(false));
  }, [id]);

  const handleRegister = async (e) => {
    e.preventDefault();
    if (submitting || !selectedTeamId || !tournament) return;
    const existingIds = (tournament.participatingTeams || []).map((t) => t.id);
    if (existingIds.includes(Number(selectedTeamId))) {
      setFeedback({ type: 'error', message: 'This team is already registered.' });
      return;
    }

    setSubmitting(true);
    try {
      const updated = await updateTournamentApi(id, {
        name: tournament.name,
        shortCode: tournament.shortCode,
        logoUrl: tournament.logoUrl,
        season: tournament.season,
        organizerName: tournament.organizerName,
        location: tournament.location,
        startDate: tournament.startDate,
        endDate: tournament.endDate,
        registrationDeadline: tournament.registrationDeadline,
        format: tournament.format,
        tournamentType: tournament.tournamentType,
        maxTeams: tournament.maxTeams,
        status: tournament.status,
        entryFee: tournament.entryFee || null,
        contactDetails: tournament.contactDetails || null,
        description: tournament.description,
        venueInfo: tournament.venueInfo || null,
        rulesSummary: tournament.rulesSummary || null,
        winPoints: tournament.winPoints ?? 2,
        tiePoints: tournament.tiePoints ?? 1,
        noResultPoints: tournament.noResultPoints ?? 1,
        lossPoints: tournament.lossPoints ?? 0,
        qualifiersCount: tournament.qualifiersCount ?? 4,
        tieBreakerRule: tournament.tieBreakerRule || 'NRR_THEN_WINS',
        excludeNoResultFromNrr: tournament.excludeNoResultFromNrr ?? true,
        participatingTeamIds: [...existingIds, Number(selectedTeamId)],
      });
      setTournament(updated);
      setSelectedTeamId('');
      setFeedback({ type: 'success', message: 'Team added to tournament.' });
    } catch (err) {
      setFeedback({ type: 'error', message: err.normalizedMessage || 'Unable to register team.' });
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <section className="section"><div className="container"><LoadingSkeleton count={2} /></div></section>
    );
  }

  return (
    <section className="section">
      <div className="container" style={{ maxWidth: '760px' }}>
        <div style={{ marginBottom: '1rem' }}>
          <Link to={`/tournaments/${id}`} className="btn btn-ghost">
            <ArrowLeft size={16} /> Back to Tournament
          </Link>
        </div>

        <SectionTitle
          eyebrow="Tournament Entry"
          title={tournament ? `Register Team — ${tournament.name}` : 'Tournament Registration'}
          subtitle="Add participating squads to this tournament."
        />

        {feedback.message && (
          <div className={`auth-alert ${feedback.type === 'error' ? 'auth-alert--error' : 'auth-alert--success'}`} role="status">
            {feedback.type === 'error' ? <AlertCircle size={18} /> : <CheckCircle2 size={18} />}
            <span>{feedback.message}</span>
          </div>
        )}

        <form onSubmit={handleRegister} className="dash-panel">
          <div className="form-field">
            <label htmlFor="reg-team-select" className="form-field__label">Select Team</label>
            <select
              id="reg-team-select"
              className="form-field__select"
              value={selectedTeamId}
              onChange={(e) => setSelectedTeamId(e.target.value)}
              required
            >
              <option value="">Choose a club...</option>
              {teams.map((t) => (
                <option key={t.id} value={t.id}>{t.name}</option>
              ))}
            </select>
          </div>
          <button type="submit" className="btn btn-primary" style={{ marginTop: '1rem' }} disabled={submitting}>
            <UserPlus size={16} /> {submitting ? 'Registering...' : 'Register Team'}
          </button>
        </form>
      </div>
    </section>
  );
}
