import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { AlertCircle, ArrowLeft, CheckCircle2, LogIn, Mail, Send, Smartphone } from 'lucide-react';
import AuthLayout from '../components/AuthLayout';
import BackendHealthBanner from '../components/BackendHealthBanner';
import FormInput from '../components/FormInput';
import PasswordInput from '../components/PasswordInput';
import {
  OtpCodeField,
  PhoneNumberField,
  useOtpCountdown,
  validateMobileInput,
} from '../components/MobileOtpInputs';
import { useAuth } from '../context/AuthContext';
import { validateEmail } from '../utils/validation';

export default function Login() {
  const { login, requestLoginOtp, verifyLoginOtp } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const requestedRedirect = location.state?.from?.pathname;

  const [authMode, setAuthMode] = useState('email'); // 'email' | 'otp'
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');

  const [step, setStep] = useState('phone'); // 'phone' | 'otp'
  const [countryCode, setCountryCode] = useState('+91');
  const [mobileNumber, setMobileNumber] = useState('');
  const [otp, setOtp] = useState('');
  const [maskedPhone, setMaskedPhone] = useState('');
  const [devOtpInfo, setDevOtpInfo] = useState(null);
  const [secondsLeft, setSecondsLeft] = useOtpCountdown(0);

  const [errors, setErrors] = useState({});
  const [apiError, setApiError] = useState('');
  const [infoMessage, setInfoMessage] = useState(location.state?.infoMessage || '');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const switchMode = (mode) => {
    setAuthMode(mode);
    setErrors({});
    setApiError('');
    setInfoMessage('');
  };

  const handleEmailLogin = async (event) => {
    event.preventDefault();
    const nextErrors = {
      email: validateEmail(email),
      password: password ? '' : 'Password is required.',
    };
    setErrors(nextErrors);
    if (Object.values(nextErrors).some(Boolean)) {
      setApiError('');
      return;
    }

    setApiError('');
    setIsSubmitting(true);
    const result = await login({ email: email.trim(), password });
    setIsSubmitting(false);

    if (!result.ok) {
      setApiError(result.message);
      return;
    }

    const defaultTarget =
      result.user?.accountRole === 'ADMIN' ? '/admin' : '/dashboard';
    navigate(requestedRedirect || defaultTarget, { replace: true });
  };

  const handleSendOtp = async (event) => {
    if (event) event.preventDefault();

    const phoneError = validateMobileInput(countryCode, mobileNumber);
    if (phoneError) {
      setErrors({ mobileNumber: phoneError });
      setApiError('');
      return;
    }

    setErrors({});
    setApiError('');
    setIsSubmitting(true);

    const result = await requestLoginOtp({ countryCode, mobileNumber });
    setIsSubmitting(false);

    if (!result.ok) {
      setApiError(result.message);
      return;
    }

    setMaskedPhone(result.data?.maskedPhone || `${countryCode} ${mobileNumber}`);
    setDevOtpInfo(result.data || null);
    setSecondsLeft(result.data?.resendCooldownSeconds || 60);
    setInfoMessage(result.data?.message || 'OTP sent to your mobile number.');
    setStep('otp');
  };

  const handleVerifyOtp = async (event) => {
    event.preventDefault();

    if (!/^\d{6}$/.test(otp.trim())) {
      setErrors({ otp: 'Enter the 6-digit OTP sent to your mobile number.' });
      setApiError('');
      return;
    }

    setErrors({});
    setApiError('');
    setIsSubmitting(true);

    const result = await verifyLoginOtp({ countryCode, mobileNumber, otp: otp.trim() });
    setIsSubmitting(false);

    if (!result.ok) {
      setApiError(result.message);
      return;
    }

    const defaultTarget =
      result.user?.accountRole === 'ADMIN' ? '/admin' : '/dashboard';
    navigate(requestedRedirect || defaultTarget, { replace: true });
  };

  const handleChangePhone = () => {
    setStep('phone');
    setOtp('');
    setErrors({});
    setApiError('');
    setInfoMessage('');
    setDevOtpInfo(null);
  };

  return (
    <AuthLayout
      badge="Passwordless Mobile OTP"
      visualTitle="Welcome back to the crease."
      visualSubtitle="Sign in quickly with your mobile number and a 6-digit OTP to check fixtures, squads, and live scores."
      title="Login to CricketHub"
      subtitle={
        authMode === 'email'
          ? 'Sign in with your email address and password.'
          : step === 'phone'
            ? 'Enter your mobile number to receive a 6-digit verification OTP.'
            : `Verify the 6-digit OTP sent to ${maskedPhone}.`
      }
    >
      <BackendHealthBanner />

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

      <div style={{ display: 'flex', gap: '0.5rem', marginBottom: '1rem' }} role="tablist" aria-label="Login method">
        <button
          type="button"
          role="tab"
          aria-selected={authMode === 'email'}
          className={`btn btn-sm ${authMode === 'email' ? 'btn-primary' : 'btn-ghost'}`}
          style={{ flex: 1 }}
          onClick={() => switchMode('email')}
        >
          <Mail size={15} /> Email &amp; Password
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={authMode === 'otp'}
          className={`btn btn-sm ${authMode === 'otp' ? 'btn-primary' : 'btn-ghost'}`}
          style={{ flex: 1 }}
          onClick={() => switchMode('otp')}
        >
          <Smartphone size={15} /> Mobile OTP
        </button>
      </div>

      {authMode === 'email' ? (
        <form className="auth-form" onSubmit={handleEmailLogin} noValidate>
          <FormInput
            id="login-email"
            name="email"
            type="email"
            label="Email Address"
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
            id="login-password"
            name="password"
            label="Password"
            placeholder="Enter your password"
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

          <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: '0.5rem', fontSize: '0.85rem' }}>
            <Link to="/forgot-password" className="auth-link">
              Forgot password?
            </Link>
            <Link to="/verify-email" className="auth-link">
              Verify email
            </Link>
          </div>

          <button
            type="submit"
            className="btn btn-primary btn-lg auth-submit"
            disabled={isSubmitting}
          >
            <LogIn size={18} />
            {isSubmitting ? 'Signing in...' : 'Sign In'}
          </button>
        </form>
      ) : step === 'phone' ? (
        <form className="auth-form" onSubmit={handleSendOtp} noValidate>
          <PhoneNumberField
            id="login-mobile"
            countryCode={countryCode}
            mobileNumber={mobileNumber}
            onCountryCodeChange={setCountryCode}
            onMobileChange={(val) => {
              setMobileNumber(val);
              if (errors.mobileNumber) setErrors({});
              setApiError('');
            }}
            error={errors.mobileNumber}
          />

          <button
            type="submit"
            className="btn btn-primary btn-lg auth-submit"
            disabled={isSubmitting}
          >
            <Send size={18} />
            {isSubmitting ? 'Sending OTP...' : 'Send OTP'}
          </button>
        </form>
      ) : (
        <form className="auth-form" onSubmit={handleVerifyOtp} noValidate>
          <OtpCodeField
            id="login-otp"
            otp={otp}
            onOtpChange={(val) => {
              setOtp(val);
              if (errors.otp) setErrors({});
              setApiError('');
            }}
            error={errors.otp}
            maskedPhone={maskedPhone}
            secondsLeft={secondsLeft}
            onResend={() => handleSendOtp()}
            isResending={isSubmitting}
            devOtpInfo={devOtpInfo}
          />

          <button
            type="submit"
            className="btn btn-primary btn-lg auth-submit"
            disabled={isSubmitting}
          >
            <LogIn size={18} />
            {isSubmitting ? 'Verifying...' : 'Verify and Login'}
          </button>

          <button
            type="button"
            className="auth-text-btn"
            onClick={handleChangePhone}
          >
            <ArrowLeft size={15} />
            Change mobile number
          </button>
        </form>
      )}

      <div className="auth-card__footer">
        <div>
          New to CricketHub?{' '}
          <Link to="/register" className="auth-link">
            Create an account
          </Link>
        </div>
        <div style={{ marginTop: '0.55rem' }}>
          Have a legacy email account?{' '}
          <Link to="/forgot-password" className="auth-link">
            Link &amp; verify mobile number
          </Link>
        </div>
      </div>
    </AuthLayout>
  );
}
