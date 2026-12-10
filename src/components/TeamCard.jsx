import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowUpRight, Check, Clock, MapPin, Shield, UserPlus } from 'lucide-react';
import { resolveUploadUrl } from '../services/api/userProfileApi';
import '../styles/components.css';
import '../styles/teams.css';

export default function TeamCard({
  team,
  membershipStatus = null,
  onJoinTeam = null,
}) {
  const [logoFailed, setLogoFailed] = useState(false);
  const playerCount = Array.isArray(team.squadPlayers)
    ? team.squadPlayers.length
    : Array.isArray(team.members)
      ? team.members.length
      : team.membersCount ?? 0;

  const matchesCount = team.stats?.matchesPlayed ?? team.matchesPlayed ?? 0;
  const winRate = team.stats?.winRate ?? team.winRate ?? '0%';

  const renderJoinButton = () => {
    if (!onJoinTeam) return null;

    if (membershipStatus === 'captain') {
      return (
        <span className="dash-badge">
          <Shield size={13} />
          Captain
        </span>
      );
    }

    if (membershipStatus === 'member') {
      return (
        <span className="dash-badge">
          <Check size={13} />
          Joined
        </span>
      );
    }

    if (membershipStatus === 'pending') {
      return (
        <button type="button" className="btn btn-secondary" disabled>
          <Clock size={15} />
          Pending
        </button>
      );
    }

    return (
      <button
        type="button"
        className="btn btn-primary"
        onClick={() => onJoinTeam(team.id)}
      >
        <UserPlus size={15} />
        Join Team
      </button>
    );
  };

  return (
    <article className="team-card">
      <div className="team-card__header">
        <div
          className={`team-card__crest team-card__crest--${team.crestTheme || 'emerald'}`}
          aria-hidden="true"
        >
          {team.logoUrl && !logoFailed ? (
            <img
              src={resolveUploadUrl(team.logoUrl)}
              alt={`${team.name} logo`}
              onError={() => setLogoFailed(true)}
            />
          ) : (
            team.shortCode
          )}
        </div>
        <div className="team-card__identity">
          <h3 className="team-card__name">{team.name}</h3>
          <p className="team-card__location">
            <MapPin size={14} />
            {team.location}
          </p>
        </div>
      </div>

      <p className="team-card__summary">{team.description}</p>

      {team.captainName && (
        <p className="team-card__captain">
          <Shield size={14} style={{ color: 'var(--accent-secondary)' }} />
          <span>
            Captain: <strong>{team.captainName}</strong>
          </span>
        </p>
      )}

      <div className="team-card__meta">
        <div className="team-card__stat">
          <span className="team-card__stat-label">Players</span>
          <span className="team-card__stat-value">
            {playerCount}
            {team.maxCapacity ? `/${team.maxCapacity}` : ''}
          </span>
        </div>
        <div className="team-card__stat">
          <span className="team-card__stat-label">Matches</span>
          <span className="team-card__stat-value">{matchesCount}</span>
        </div>
        <div className="team-card__stat">
          <span className="team-card__stat-label">Win Rate</span>
          <span className="team-card__stat-value">{winRate}</span>
        </div>
      </div>

      <div className="team-card__footer">
        <span className="team-card__badge">
          {team.format}
          {team.category ? ` • ${team.category}` : ''}
        </span>

        <div className="team-card__actions">
          <Link to={`/teams/${team.id}`} className="btn btn-outline-accent">
            View Team
            <ArrowUpRight size={15} />
          </Link>
          {renderJoinButton()}
        </div>
      </div>
    </article>
  );
}
