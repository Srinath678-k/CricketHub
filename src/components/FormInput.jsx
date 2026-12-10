import { AlertCircle } from 'lucide-react';
import '../styles/auth.css';

export default function FormInput({
  id,
  name,
  label,
  type = 'text',
  value,
  onChange,
  placeholder,
  autoComplete,
  icon: Icon = null,
  error = '',
  required = false,
  ...rest
}) {
  const errorId = `${id}-error`;

  return (
    <div className="form-field">
      <label htmlFor={id} className="form-field__label">
        {label}
      </label>

      <div className="form-field__control">
        {Icon && (
          <span className="form-field__icon" aria-hidden="true">
            <Icon size={17} />
          </span>
        )}

        <input
          id={id}
          name={name || id}
          type={type}
          value={value}
          onChange={onChange}
          placeholder={placeholder}
          autoComplete={autoComplete}
          required={required}
          {...rest}
          aria-invalid={Boolean(error)}
          aria-describedby={error ? errorId : undefined}
          className={`form-field__input ${Icon ? 'form-field__input--with-icon' : ''} ${
            error ? 'form-field__input--error' : ''
          }`}
        />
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
