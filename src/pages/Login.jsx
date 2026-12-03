import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { AlertCircle, ArrowLeft, CheckCircle2, LogIn, Send } from 'lucide-react';
import AuthLayout from '../components/AuthLayout';
import BackendHealthBanner from '../components/BackendHealthBanner';
import {
  OtpCodeField,
  PhoneNumberField,
  useOtpCountdown,
  validateMobileInput,
} from '../components/MobileOtpInputs';
import { useAuth } from '../context/AuthContext';

export default function Login() {
  const { requestLoginOtp, verifyLoginOtp } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const requestedRedirect = location.state?.from?.pathname;

  const [step, setStep] = useState('phone'); // 'phone' | 'otp'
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
        step === 'phone'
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

      {step === 'phone' ? (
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
