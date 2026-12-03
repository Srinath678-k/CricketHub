import { AlertCircle } from 'lucide-react';
import '../../styles/auth.css';

export default function TeamSelector({
  id,
  name,
  label,
  value,
  onChange,
  teams,
  disabledTeamId = '',
  error = '',
}) {
  return (
    <div className="form-field">
      <label htmlFor={id} className="form-field__label">
        {label}
      </label>

      <select
        id={id}
        name={name}
        value={value}
        onChange={onChange}
        aria-invalid={Boolean(error)}
        className={`form-field__select ${error ? 'form-field__input--error' : ''}`}
      >
        <option value="">Select a team...</option>
        {teams.map((team) => (
          <option
            key={team.id}
            value={team.id}
            disabled={Boolean(disabledTeamId && team.id === disabledTeamId)}
          >
            {team.name} ({team.location})
          </option>
        ))}
      </select>

      {error && (
        <span className="form-field__error" role="alert">
          <AlertCircle size={14} aria-hidden="true" />
          {error}
        </span>
      )}
    </div>
  );
}
