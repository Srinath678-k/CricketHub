import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AlertCircle, ArrowLeft, CheckCircle2, Mail, Send, ShieldCheck } from 'lucide-react';
import AuthLayout from '../components/AuthLayout';
import FormInput from '../components/FormInput';
import PasswordInput from '../components/PasswordInput';
import {
  OtpCodeField,
  PhoneNumberField,
  useOtpCountdown,
  validateMobileInput,
} from '../components/MobileOtpInputs';
import { useAuth } from '../context/AuthContext';
import { forgotPasswordApi } from '../services/api/authApi';
import { validateEmail } from '../utils/validation';

export default function ForgotPassword() {
  const { requestMigrationOtp, verifyMigrationOtp } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState('email'); // 'email' | 'migrate'
  const [step, setStep] = useState('credentials'); // 'credentials' | 'otp'
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [countryCode, setCountryCode] = useState('+91');
  const [mobileNumber, setMobileNumber] = useState('');
  const [otp, setOtp] = useState('');
  const [maskedPhone, setMaskedPhone] = useState('');
  const [devOtpInfo, setDevOtpInfo] = useState(null);
  const [secondsLeft, setSecondsLeft] = useOtpCountdown(0);

  const [errors, setErrors] = useState({});
  const [apiError, setApiError] = useState('');
  const [infoMessage, setInfoMessage] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleRequestPasswordReset = async (event) => {
    event.preventDefault();
    const emailError = validateEmail(email);
    setErrors({ email: emailError });
    if (emailError) {
      setApiError('');
      return;
    }

    setApiError('');
    setInfoMessage('');
    setIsSubmitting(true);
    try {
      const res = await forgotPasswordApi(email.trim());
      const payload = res?.data || {};
      setInfoMessage(
        payload.message ||
          res?.message ||
          'If an account exists for that email, a password reset link has been sent.'
      );
    } catch (error) {
      setApiError(
        error?.response?.data?.message || 'Unable to process password reset request.'
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleRequestMigrationOtp = async (event) => {
    if (event) event.preventDefault();

    const nextErrors = {
      email: validateEmail(email),
      password: password ? '' : 'Your existing account password is required to verify ownership.',
      mobileNumber: validateMobileInput(countryCode, mobileNumber),
    };
    setErrors(nextErrors);

    if (Object.values(nextErrors).some(Boolean)) {
      setApiError('');
      return;
    }

    setApiError('');
    setIsSubmitting(true);

    const result = await requestMigrationOtp({
      email: email.trim(),
      password,
      countryCode,
      mobileNumber: mobileNumber.trim(),
    });
    setIsSubmitting(false);

    if (!result.ok) {
      setApiError(result.message);
      return;
    }

    setMaskedPhone(result.data?.maskedPhone || `${countryCode} ${mobileNumber}`);
    setDevOtpInfo(result.data || null);
    setSecondsLeft(result.data?.resendCooldownSeconds || 60);
    setInfoMessage(result.data?.message || 'Verification OTP sent to your mobile number.');
    setStep('otp');
  };

  const handleVerifyMigration = async (event) => {
    event.preventDefault();
    if (!/^\d{6}$/.test(otp.trim())) {
      setErrors({ otp: 'Enter the 6-digit verification OTP.' });
      setApiError('');
      return;
    }

    setErrors({});
    setApiError('');
    setIsSubmitting(true);

    const result = await verifyMigrationOtp({
      email: email.trim(),
      password,
      countryCode,
      mobileNumber: mobileNumber.trim(),
      otp: otp.trim(),
    });
    setIsSubmitting(false);

    if (!result.ok) {
      setApiError(result.message);
      return;
    }

    const defaultTarget =
      result.user?.accountRole === 'ADMIN' ? '/admin' : '/dashboard';
    navigate(defaultTarget, { replace: true });
  };

  return (
    <AuthLayout
      badge="Account Recovery & Migration"
      visualTitle="Switch to passwordless Mobile OTP."
      visualSubtitle="CricketHub now uses mobile OTP login. Existing email accounts can verify ownership once to link a mobile number."
      title="Link & Verify Mobile Number"
      subtitle={
        step === 'credentials'
          ? 'Verify your existing email and password, then add your mobile number for OTP login.'
          : `Enter the 6-digit OTP sent to ${maskedPhone} to complete account migration.`
      }
    >
      {apiError && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={18} className="auth-alert__icon" aria-hidden="true" />
          <span>{apiError}</span>
        </div>
      )}

      {infoMessage && !apiError && (
        <div className="auth-alert auth-alert--info" role="status">
          <CheckCircle2 size={18} className="auth-alert__icon" aria-hidden="true" />
          <span>{infoMessage}</span>
        </div>
      )}

      <div style={{ display: 'flex', gap: '0.5rem', marginBottom: '1rem' }} role="tablist" aria-label="Recovery mode">
        <button
          type="button"
          role="tab"
          aria-selected={mode === 'email'}
          className={`btn btn-sm ${mode === 'email' ? 'btn-primary' : 'btn-ghost'}`}
          style={{ flex: 1 }}
          onClick={() => {
            setMode('email');
            setErrors({});
            setApiError('');
            setInfoMessage('');
          }}
        >
          Reset via Email
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={mode === 'migrate'}
          className={`btn btn-sm ${mode === 'migrate' ? 'btn-primary' : 'btn-ghost'}`}
          style={{ flex: 1 }}
          onClick={() => {
            setMode('migrate');
            setErrors({});
            setApiError('');
            setInfoMessage('');
          }}
        >
          Link Mobile OTP
        </button>
      </div>

      {mode === 'email' ? (
        <form className="auth-form" onSubmit={handleRequestPasswordReset} noValidate>
          <FormInput
            id="forgot-email"
            name="email"
            type="email"
            label="Account Email"
            placeholder="you@crickethub.com"
            autoComplete="email"
            icon={Mail}
            value={email}
            onChange={(e) => {
              setEmail(e.target.value);
              if (errors.email) setErrors((prev) => ({ ...prev, email: '' }));
              setApiError('');
            }}
            error={errors.email}
            required
          />

          <button
            type="submit"
            className="btn btn-primary btn-lg auth-submit"
            disabled={isSubmitting}
          >
            <Send size={17} />
            {isSubmitting ? 'Sending Reset Link...' : 'Send Password Reset Email'}
          </button>
        </form>
      ) : step === 'credentials' ? (
        <form className="auth-form" onSubmit={handleRequestMigrationOtp} noValidate>
          <FormInput
            id="migrate-email"
            name="email"
            type="email"
            label="Existing Account Email"
            placeholder="you@crickethub.com"
            autoComplete="email"
            icon={Mail}
            value={email}
            onChange={(e) => {
              setEmail(e.target.value);
              if (errors.email) setErrors((prev) => ({ ...prev, email: '' }));
              setApiError('');
            }}
            error={errors.email}
            required
          />

          <PasswordInput
            id="migrate-password"
            name="password"
            label="Existing Account Password"
            placeholder="Enter your existing password"
            autoComplete="current-password"
            value={password}
            onChange={(e) => {
              setPassword(e.target.value);
              if (errors.password) setErrors((prev) => ({ ...prev, password: '' }));
              setApiError('');
            }}
            error={errors.password}
            required
          />

          <PhoneNumberField
            id="migrate-mobile"
            countryCode={countryCode}
            mobileNumber={mobileNumber}
            onCountryCodeChange={setCountryCode}
            onMobileChange={(val) => {
              setMobileNumber(val);
              if (errors.mobileNumber) setErrors((prev) => ({ ...prev, mobileNumber: '' }));
              setApiError('');
            }}
            error={errors.mobileNumber}
          />

          <button
            type="submit"
            className="btn btn-primary btn-lg auth-submit"
            disabled={isSubmitting}
          >
            <Send size={17} />
            {isSubmitting ? 'Verifying & Sending OTP...' : 'Send Verification OTP'}
          </button>
        </form>
      ) : (
        <form className="auth-form" onSubmit={handleVerifyMigration} noValidate>
          <OtpCodeField
            id="migrate-otp"
            otp={otp}
            onOtpChange={(val) => {
              setOtp(val);
              if (errors.otp) setErrors({});
              setApiError('');
            }}
            error={errors.otp}
            maskedPhone={maskedPhone}
            secondsLeft={secondsLeft}
            onResend={() => handleRequestMigrationOtp()}
            isResending={isSubmitting}
            devOtpInfo={devOtpInfo}
          />

          <button
            type="submit"
            className="btn btn-primary btn-lg auth-submit"
            disabled={isSubmitting}
          >
            <ShieldCheck size={18} />
            {isSubmitting ? 'Completing Migration...' : 'Verify & Migrate Account'}
          </button>

          <button
            type="button"
            className="auth-text-btn"
            onClick={() => {
              setStep('credentials');
              setOtp('');
              setApiError('');
              setInfoMessage('');
            }}
          >
            <ArrowLeft size={15} />
            Edit account details
          </button>
        </form>
      )}

      <div className="auth-card__footer">
        <Link to="/login" className="auth-link auth-back-link">
          <ArrowLeft size={16} />
          Back to Mobile OTP Login
        </Link>
      </div>
    </AuthLayout>
  );
}
