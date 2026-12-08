import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  AlertCircle,
  ArrowLeft,
  AtSign,
  CheckCircle2,
  Mail,
  Send,
  Smartphone,
  User,
  UserPlus,
} from 'lucide-react';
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
import { validateEmail, validateFullName } from '../utils/validation';

export default function Register() {
  const { register, requestRegistrationOtp, verifyRegistrationOtp } = useAuth();
  const navigate = useNavigate();

  const [authMode, setAuthMode] = useState('email'); // 'email' | 'otp'
  const [step, setStep] = useState('details'); // 'details' | 'otp'
  const [formValues, setFormValues] = useState({
    fullName: '',
    username: '',
    countryCode: '+91',
    mobileNumber: '',
    email: '',
    password: '',
    confirmPassword: '',
    termsAccepted: false,
  });
  const [otp, setOtp] = useState('');
  const [maskedPhone, setMaskedPhone] = useState('');
  const [devOtpInfo, setDevOtpInfo] = useState(null);
  const [secondsLeft, setSecondsLeft] = useOtpCountdown(0);

  const [errors, setErrors] = useState({});
  const [apiError, setApiError] = useState('');
  const [infoMessage, setInfoMessage] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleChange = (event) => {
    const { name, value, type, checked } = event.target;
    const nextValue = type === 'checkbox' ? checked : value;
    setFormValues((prev) => ({ ...prev, [name]: nextValue }));
    setApiError('');
    if (errors[name]) {
      setErrors((prev) => ({ ...prev, [name]: '' }));
    }
  };

  const validateDetails = () => {
    const trimmedUsername = formValues.username.trim();
    const usernameError = !trimmedUsername
      ? 'Username is required.'
      : trimmedUsername.length < 3
        ? 'Username must be at least 3 characters.'
        : !/^[a-zA-Z0-9_.-]+$/.test(trimmedUsername)
          ? 'Username may only contain letters, numbers, dots, underscores, and hyphens.'
          : '';

    const emailTrimmed = formValues.email.trim();
    const nextErrors = {
      fullName: validateFullName(formValues.fullName),
      username: usernameError,
      mobileNumber: validateMobileInput(formValues.countryCode, formValues.mobileNumber),
      email: emailTrimmed ? validateEmail(emailTrimmed) : '',
      termsAccepted: formValues.termsAccepted
        ? ''
        : 'You must accept the terms and conditions to continue.',
    };
    setErrors(nextErrors);
    return !Object.values(nextErrors).some(Boolean);
  };

  const switchMode = (mode) => {
    setAuthMode(mode);
    setErrors({});
    setApiError('');
    setInfoMessage('');
  };

  const handleEmailRegister = async (event) => {
    event.preventDefault();
    const trimmedUsername = formValues.username.trim();
    const usernameError = !trimmedUsername
      ? 'Username is required.'
      : trimmedUsername.length < 3
        ? 'Username must be at least 3 characters.'
        : !/^[a-zA-Z0-9_.-]+$/.test(trimmedUsername)
          ? 'Username may only contain letters, numbers, dots, underscores, and hyphens.'
          : '';
    const nextErrors = {
      fullName: validateFullName(formValues.fullName),
      username: usernameError,
      email: validateEmail(formValues.email),
      password:
        formValues.password.length >= 8
          ? ''
          : 'Password must be at least 8 characters.',
      confirmPassword:
        formValues.confirmPassword === formValues.password
          ? ''
          : 'Passwords do not match.',
      termsAccepted: formValues.termsAccepted
        ? ''
        : 'You must accept the terms and conditions to continue.',
    };
    setErrors(nextErrors);
    if (Object.values(nextErrors).some(Boolean)) {
      setApiError('');
      return;
    }

    setApiError('');
    setIsSubmitting(true);
    const result = await register({
      fullName: formValues.fullName.trim(),
      username: trimmedUsername,
      email: formValues.email.trim(),
      password: formValues.password,
      confirmPassword: formValues.confirmPassword,
    });
    setIsSubmitting(false);

    if (!result.ok) {
      setApiError(result.message);
      if (result.fieldErrors && Object.keys(result.fieldErrors).length > 0) {
        setErrors((prev) => ({ ...prev, ...result.fieldErrors }));
      }
      return;
    }

    const successMsg =
      result.message ||
      'Account created! Please check your email for a verification link if required, then sign in.';
    navigate('/login', {
      replace: true,
      state: { infoMessage: successMsg },
    });
  };

  const handleSendOtp = async (event) => {
    if (event) event.preventDefault();
    if (!validateDetails()) {
      setApiError('');
      return;
    }

    setApiError('');
    setIsSubmitting(true);

    const result = await requestRegistrationOtp({
      fullName: formValues.fullName.trim(),
      username: formValues.username.trim(),
      countryCode: formValues.countryCode,
      mobileNumber: formValues.mobileNumber.trim(),
      email: formValues.email.trim() || null,
      termsAccepted: formValues.termsAccepted,
    });
    setIsSubmitting(false);

    if (!result.ok) {
      setApiError(result.message);
      if (result.fieldErrors && Object.keys(result.fieldErrors).length > 0) {
        setErrors((prev) => ({ ...prev, ...result.fieldErrors }));
      }
      return;
    }

    setMaskedPhone(
      result.data?.maskedPhone || `${formValues.countryCode} ${formValues.mobileNumber}`
    );
    setDevOtpInfo(result.data || null);
    setSecondsLeft(result.data?.resendCooldownSeconds || 60);
    setInfoMessage(result.data?.message || 'Verification OTP sent.');
    setStep('otp');
  };

  const handleVerifyAndCreate = async (event) => {
    event.preventDefault();
    if (!/^\d{6}$/.test(otp.trim())) {
      setErrors({ otp: 'Enter the 6-digit verification OTP.' });
      setApiError('');
      return;
    }

    setErrors({});
    setApiError('');
    setIsSubmitting(true);

    const result = await verifyRegistrationOtp({
      countryCode: formValues.countryCode,
      mobileNumber: formValues.mobileNumber.trim(),
      otp: otp.trim(),
    });
    setIsSubmitting(false);

    if (!result.ok) {
      setApiError(result.message);
      return;
    }

    navigate('/dashboard', { replace: true });
  };

  return (
    <AuthLayout
      badge="Join the Community"
      visualTitle="Step onto the pitch with CricketHub."
      visualSubtitle="Create your CricketHub account using mobile OTP verification to join teams, track stats, and score matches live."
      title="Create Your Account"
      subtitle={
        authMode === 'email'
          ? 'Create your CricketHub account with your email address and password.'
          : step === 'details'
            ? 'Enter your details and verify your mobile number with an OTP.'
            : `Enter the 6-digit OTP sent to ${maskedPhone} to activate your account.`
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

      <div style={{ display: 'flex', gap: '0.5rem', marginBottom: '1rem' }} role="tablist" aria-label="Registration method">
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
        <form className="auth-form" onSubmit={handleEmailRegister} noValidate>
          <FormInput
            id="reg-email-fullName"
            name="fullName"
            type="text"
            label="Full Name"
            placeholder="Virat Sharma"
            autoComplete="name"
            icon={User}
            value={formValues.fullName}
            onChange={handleChange}
            error={errors.fullName}
            required
          />

          <FormInput
            id="reg-email-username"
            name="username"
            type="text"
            label="Username"
            placeholder="virat_sharma"
            autoComplete="username"
            icon={AtSign}
            value={formValues.username}
            onChange={handleChange}
            error={errors.username}
            required
          />

          <FormInput
            id="reg-email-address"
            name="email"
            type="email"
            label="Email Address"
            placeholder="you@crickethub.com"
            autoComplete="email"
            icon={Mail}
            value={formValues.email}
            onChange={handleChange}
            error={errors.email}
            required
          />

          <PasswordInput
            id="reg-email-password"
            name="password"
            label="Password"
            placeholder="Minimum 8 characters"
            autoComplete="new-password"
            value={formValues.password}
            onChange={handleChange}
            error={errors.password}
            required
          />

          <PasswordInput
            id="reg-email-confirm-password"
            name="confirmPassword"
            label="Confirm Password"
            placeholder="Re-enter your password"
            autoComplete="new-password"
            value={formValues.confirmPassword}
            onChange={handleChange}
            error={errors.confirmPassword}
            required
          />

          <div className="form-group">
            <label className="auth-checkbox">
              <input
                type="checkbox"
                name="termsAccepted"
                checked={formValues.termsAccepted}
                onChange={handleChange}
                className="auth-checkbox__input"
              />
              <span className="auth-checkbox__text">
                I agree to the CricketHub Terms &amp; Conditions and Community Guidelines.
              </span>
            </label>
            {errors.termsAccepted && (
              <p className="form-error" role="alert">
                {errors.termsAccepted}
              </p>
            )}
          </div>

          <button
            type="submit"
            className="btn btn-primary btn-lg auth-submit"
            disabled={isSubmitting}
          >
            <UserPlus size={18} />
            {isSubmitting ? 'Creating Account...' : 'Create Account'}
          </button>
        </form>
      ) : step === 'details' ? (
        <form className="auth-form" onSubmit={handleSendOtp} noValidate>
          <FormInput
            id="reg-fullName"
            name="fullName"
            type="text"
            label="Full Name"
            placeholder="Virat Sharma"
            autoComplete="name"
            icon={User}
            value={formValues.fullName}
            onChange={handleChange}
            error={errors.fullName}
            required
          />

          <FormInput
            id="reg-username"
            name="username"
            type="text"
            label="Username"
            placeholder="virat_sharma"
            autoComplete="username"
            icon={AtSign}
            value={formValues.username}
            onChange={handleChange}
            error={errors.username}
            required
          />

          <PhoneNumberField
            id="reg-mobile"
            countryCode={formValues.countryCode}
            mobileNumber={formValues.mobileNumber}
            onCountryCodeChange={(cc) =>
              setFormValues((prev) => ({ ...prev, countryCode: cc }))
            }
            onMobileChange={(val) => {
              setFormValues((prev) => ({ ...prev, mobileNumber: val }));
              if (errors.mobileNumber) setErrors((prev) => ({ ...prev, mobileNumber: '' }));
              setApiError('');
            }}
            error={errors.mobileNumber || errors.phone}
          />

          <FormInput
            id="reg-email"
            name="email"
            type="email"
            label="Email Address (Optional)"
            placeholder="you@crickethub.com"
            autoComplete="email"
            icon={Mail}
            value={formValues.email}
            onChange={handleChange}
            error={errors.email}
          />

          <div className="form-group">
            <label className="auth-checkbox">
              <input
                type="checkbox"
                name="termsAccepted"
                checked={formValues.termsAccepted}
                onChange={handleChange}
                className="auth-checkbox__input"
              />
              <span className="auth-checkbox__text">
                I agree to the CricketHub Terms &amp; Conditions and Community Guidelines.
              </span>
            </label>
            {errors.termsAccepted && (
              <p className="form-error" role="alert">
                {errors.termsAccepted}
              </p>
            )}
          </div>

          <button
            type="submit"
            className="btn btn-primary btn-lg auth-submit"
            disabled={isSubmitting}
          >
            <Send size={18} />
            {isSubmitting ? 'Sending Verification OTP...' : 'Send OTP'}
          </button>
        </form>
      ) : (
        <form className="auth-form" onSubmit={handleVerifyAndCreate} noValidate>
          <OtpCodeField
            id="reg-otp"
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
            <UserPlus size={18} />
            {isSubmitting ? 'Creating Account...' : 'Create Account'}
          </button>

          <button
            type="button"
            className="auth-text-btn"
            onClick={() => {
              setStep('details');
              setOtp('');
              setApiError('');
              setInfoMessage('');
            }}
          >
            <ArrowLeft size={15} />
            Edit details or mobile number
          </button>
        </form>
      )}

      <div className="auth-card__footer">
        Already have an account?{' '}
        <Link to="/login" className="auth-link">
          Login with Mobile OTP
        </Link>
      </div>
    </AuthLayout>
  );
}
