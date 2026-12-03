import { useState } from 'react';
import { AlertCircle, Eye, EyeOff, Lock } from 'lucide-react';
import '../styles/auth.css';

export default function PasswordInput({
  id,
  name,
  label,
  value,
  onChange,
  placeholder = 'Enter your password',
  autoComplete = 'current-password',
  error = '',
  required = false,
}) {
  const [isVisible, setIsVisible] = useState(false);
  const errorId = `${id}-error`;

  return (
    <div className="form-field">
      <label htmlFor={id} className="form-field__label">
        {label}
      </label>

      <div className="form-field__control">
        <span className="form-field__icon" aria-hidden="true">
          <Lock size={17} />
        </span>

        <input
          id={id}
          name={name || id}
          type={isVisible ? 'text' : 'password'}
          value={value}
          onChange={onChange}
          placeholder={placeholder}
          autoComplete={autoComplete}
          required={required}
          aria-invalid={Boolean(error)}
          aria-describedby={error ? errorId : undefined}
          className={`form-field__input form-field__input--with-icon form-field__input--with-toggle ${
            error ? 'form-field__input--error' : ''
          }`}
        />

        <button
          type="button"
          className="form-field__toggle"
          onClick={() => setIsVisible((prev) => !prev)}
          aria-label={isVisible ? `Hide ${label.toLowerCase()}` : `Show ${label.toLowerCase()}`}
          aria-pressed={isVisible}
        >
          {isVisible ? <EyeOff size={17} /> : <Eye size={17} />}
        </button>
      </div>

      {error && (
        <span id={errorId} className="form-field__error" role="alert">
          <AlertCircle size={14} aria-hidden="true" />
          {error}
        </span>
      )}
    </div>
  );
}
