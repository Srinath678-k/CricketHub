import { Link } from 'react-router-dom';
import '../../styles/teams.css';

export default function RegistrationCard({ registration, actions = null }) {
  const { team, status, submittedAt } = registration;
  const pillClass =
    status === 'approved'
      ? 'status-pill--accepted'
      : status === 'rejected'
        ? 'status-pill--rejected'
        : 'status-pill--pending';

  return (
    <div className="request-row">
      <div className="request-row__info">
        <Link to={`/teams/${team.id}`} className="request-row__title">
          {team.name}
        </Link>
        <span className="request-row__meta">
          {team.location} &bull; Captain: {team.captainName} &bull; Submitted {submittedAt}
        </span>
      </div>

      <div className="request-row__actions">
        <span className={`status-pill ${pillClass}`}>{status}</span>
        {actions}
      </div>
    </div>
  );
}
