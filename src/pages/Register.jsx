import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  AlertCircle,
  AtSign,
  Mail,
  Smartphone,
  User,
  UserPlus,
} from 'lucide-react';
import AuthLayout from '../components/AuthLayout';
import DemoLoginButton from '../components/DemoLoginButton';
import FormInput from '../components/FormInput';
import PasswordInput from '../components/PasswordInput';
import { useAuth } from '../context/AuthContext';
import { validateEmail, validateFullName } from '../utils/validation';

function validateOptionalPhone(phone) {
  const trimmed = (phone || '').trim();
  if (!trimmed) return '';
  const digits = trimmed.replace(/\D/g, '');
  if (!/^\+?[\d\s()-]{7,20}$/.test(trimmed) || digits.length < 7 || digits.length > 15) {
    return 'Please enter a valid mobile number (7 to 15 digits).';
  }
  return '';
}

export default function Register() {
  const { register, isDemoConfigured } = useAuth();
  const navigate = useNavigate();

  const [formValues, setFormValues] = useState({
    fullName: '',
    username: '',
    email: '',
    phone: '',
    password: '',
    confirmPassword: '',
    termsAccepted: false,
  });

  const [errors, setErrors] = useState({});
  const [apiError, setApiError] = useState('');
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

  const handleEmailRegister = async (event) => {
    event.preventDefault();
    if (isSubmitting) return;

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
      phone: validateOptionalPhone(formValues.phone),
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
      phone: formValues.phone.trim() || null,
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

  return (
    <AuthLayout
      badge="Create Your Account"
      visualTitle="Step onto the pitch with CricketHub."
      visualSubtitle="Join local clubs, track tournament standings, and follow ball-by-ball scorecards."
      title="Register on CricketHub"
      subtitle="Create your account with your email address and password."
    >
      {apiError && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={18} className="auth-alert__icon" aria-hidden="true" />
          <span>{apiError}</span>
        </div>
      )}

      {isDemoConfigured && (
        <div style={{ marginBottom: '1rem' }}>
          <DemoLoginButton
            variant="outline"
            label="Just exploring? Try the demo account"
            className="auth-submit"
          />
        </div>
      )}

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

        <FormInput
          id="reg-phone-optional"
          name="phone"
          type="tel"
          label="Mobile Number (Optional)"
          placeholder="+91 98765 43210"
          autoComplete="tel"
          icon={Smartphone}
          value={formValues.phone}
          onChange={handleChange}
          error={errors.phone}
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

      <div className="auth-card__footer">
        Already have an account?{' '}
        <Link to="/login" className="auth-link">
          Sign in instead
        </Link>
      </div>
    </AuthLayout>
  );
}
