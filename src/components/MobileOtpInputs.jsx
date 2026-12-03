import { useEffect, useState } from 'react';
import { KeyRound, Phone, RefreshCw } from 'lucide-react';

export const COUNTRY_CODES = [
  { code: '+91', label: 'IN (+91)' },
  { code: '+1', label: 'US (+1)' },
  { code: '+44', label: 'UK (+44)' },
  { code: '+61', label: 'AU (+61)' },
  { code: '+971', label: 'AE (+971)' },
];

export function validateMobileInput(countryCode, mobileNumber) {
  const digits = (mobileNumber || '').replace(/[\s\-()]/g, '');
  if (!digits) {
    return 'Mobile number is required.';
  }
  if (countryCode === '+91') {
    const cleaned = digits.startsWith('0') && digits.length === 11 ? digits.slice(1) : digits;
    if (!/^[6-9]\d{9}$/.test(cleaned)) {
      return 'Enter a valid 10-digit Indian mobile number starting with 6-9.';
    }
    return '';
  }
  if (!/^\d{7,14}$/.test(digits)) {
    return 'Enter a valid mobile number (7 to 14 digits).';
  }
  return '';
}

export function useOtpCountdown(initialSeconds = 0) {
  const [secondsLeft, setSecondsLeft] = useState(initialSeconds);

  useEffect(() => {
    if (secondsLeft <= 0) return undefined;
    const timer = setInterval(() => {
      setSecondsLeft((prev) => (prev > 1 ? prev - 1 : 0));
    }, 1000);
    return () => clearInterval(timer);
  }, [secondsLeft]);

  return [secondsLeft, setSecondsLeft];
}

export function PhoneNumberField({
  id = 'mobile-number',
  countryCode,
  mobileNumber,
  onCountryCodeChange,
  onMobileChange,
  error,
  disabled = false,
}) {
  return (
    <div className="form-group">
      <label htmlFor={id} className="form-label">
        Mobile Number <span className="form-required">*</span>
      </label>
      <div className="auth-phone-row">
        <select
          aria-label="Country code"
          className="auth-country-select"
          value={countryCode}
          onChange={(e) => onCountryCodeChange(e.target.value)}
          disabled={disabled}
        >
          {COUNTRY_CODES.map((c) => (
            <option key={c.code} value={c.code}>
              {c.label}
            </option>
          ))}
        </select>

        <div className={`form-input-wrap${error ? ' form-input-wrap--error' : ''}`}>
          <Phone size={17} className="form-input-icon" aria-hidden="true" />
          <input
            id={id}
            name="mobileNumber"
            type="tel"
            inputMode="numeric"
            autoComplete="tel-national"
            placeholder={countryCode === '+91' ? '9876543210' : 'Mobile number'}
            value={mobileNumber}
            onChange={(e) => onMobileChange(e.target.value.replace(/[^\d\s-]/g, ''))}
            disabled={disabled}
            className="form-input"
          />
        </div>
      </div>
      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}

export function OtpCodeField({
  id = 'otp-code',
  otp,
  onOtpChange,
  error,
  maskedPhone,
  secondsLeft,
  onResend,
  isResending,
  devOtpInfo,
}) {
  const showDevOtp =
    import.meta.env.DEV && Boolean(devOtpInfo?.devMode) && Boolean(devOtpInfo?.developmentOtp);

  return (
    <>
      {showDevOtp && (
        <div className="auth-dev-otp" role="status">
          <span>
            <strong>Development-Only OTP:</strong> {devOtpInfo.developmentOtp}
          </span>
          <span>Expires in 5m</span>
        </div>
      )}

      <div className="form-group">
        <label htmlFor={id} className="form-label">
          6-Digit Verification OTP <span className="form-required">*</span>
        </label>
        <input
          id={id}
          name="otp"
          type="text"
          inputMode="numeric"
          autoComplete="one-time-code"
          maxLength={6}
          placeholder="••••••"
          value={otp}
          onChange={(e) => onOtpChange(e.target.value.replace(/\D/g, '').slice(0, 6))}
          className="auth-otp-input"
          aria-describedby={`${id}-hint`}
        />
        <p id={`${id}-hint`} className="form-hint">
          <KeyRound size={13} aria-hidden="true" style={{ verticalAlign: 'middle', marginRight: 4 }} />
          Enter the 6-digit code sent to {maskedPhone || 'your mobile number'}. Valid for 5 minutes.
        </p>
        {error && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}
      </div>

      <div className="auth-otp-meta">
        <span>
          {secondsLeft > 0
            ? `Resend available in ${secondsLeft}s`
            : 'Did not receive the OTP?'}
        </span>
        <button
          type="button"
          className="auth-text-btn"
          onClick={onResend}
          disabled={secondsLeft > 0 || isResending}
        >
          <RefreshCw size={14} />
          {isResending ? 'Sending...' : 'Resend OTP'}
        </button>
      </div>
    </>
  );
}
