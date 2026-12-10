import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowUpRight, Calendar, MapPin, Shield, Users } from 'lucide-react';
import { resolveUploadUrl } from '../../services/api/userProfileApi';
import '../../styles/tournaments.css';

function getRegBadgeClass(regStatus) {
  if (regStatus === 'Open') return 'reg-status--open';
  if (regStatus === 'Full') return 'reg-status--full';
  return 'reg-status--closed';
}

export default function TournamentCard({ tournament }) {
  const [logoFailed, setLogoFailed] = useState(false);
  const approvedCount = Array.isArray(tournament.participatingTeams)
    ? tournament.participatingTeams.length
    : 0;
  const maxTeams = tournament.maxTeams || 8;
  const today = new Date().toISOString().slice(0, 10);
  const regStatus =
    approvedCount >= maxTeams
      ? 'Full'
      : tournament.registrationDeadline && tournament.registrationDeadline < today
        ? 'Closed'
        : 'Open';

  return (
    <article className="tournament-card">
      <div className="tournament-card__top">
        <div className="tournament-card__identity">
          <div
            className={`tournament-card__logo team-card__crest--${tournament.theme || 'emerald'}`}
            aria-hidden="true"
          >
            {tournament.logoUrl && !logoFailed ? (
              <img
                src={resolveUploadUrl(tournament.logoUrl)}
                alt={`${tournament.name} logo`}
                onError={() => setLogoFailed(true)}
              />
            ) : (
              tournament.shortCode
            )}
          </div>
          <div>
            <h3 className="tournament-card__name">{tournament.name}</h3>
            <p className="tournament-card__organizer">
              <Shield size={12} style={{ display: 'inline', verticalAlign: '-1px', marginRight: '0.25rem' }} />
              {tournament.organizerName}
            </p>
          </div>
        </div>

        <span className={`match-card__status ${getRegBadgeClass(regStatus)}`}>
          {regStatus}
        </span>
      </div>

      <div className="tournament-card__details">
        <div className="tournament-card__detail-row">
          <MapPin size={14} className="match-card__detail-icon" />
          <span>{tournament.location}</span>
        </div>
        <div className="tournament-card__detail-row">
          <Calendar size={14} className="match-card__detail-icon" />
          <span>
            {tournament.startDate} to {tournament.endDate}
          </span>
        </div>
        <div className="tournament-card__detail-row">
          <Users size={14} className="match-card__detail-icon" />
          <span>
            {approvedCount} / {maxTeams} Teams Registered
          </span>
        </div>
      </div>

      <div className="tournament-card__meta">
        <div className="team-card__stat">
          <span className="team-card__stat-label">Format</span>
          <span className="team-card__stat-value">{tournament.format}</span>
        </div>
        <div className="team-card__stat">
          <span className="team-card__stat-label">Type</span>
          <span className="team-card__stat-value" style={{ fontSize: '0.86rem' }}>
            {tournament.type}
          </span>
        </div>
        <div className="team-card__stat">
          <span className="team-card__stat-label">Status</span>
          <span className="team-card__stat-value" style={{ fontSize: '0.86rem' }}>
            {tournament.status}
          </span>
        </div>
      </div>

      <div className="tournament-card__footer">
        <span className="team-card__badge">{tournament.entryFee || 'Open'}</span>
        <Link to={`/tournaments/${tournament.id}`} className="btn btn-outline-accent">
          View Tournament
          <ArrowUpRight size={15} />
        </Link>
      </div>
    </article>
  );
}
