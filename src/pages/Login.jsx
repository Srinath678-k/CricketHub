import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { AlertCircle, CheckCircle2, Info, LogIn, Mail } from 'lucide-react';
import AuthLayout from '../components/AuthLayout';
import DemoLoginButton from '../components/DemoLoginButton';
import FormInput from '../components/FormInput';
import PasswordInput from '../components/PasswordInput';
import { useAuth } from '../context/AuthContext';
import { validateEmail } from '../utils/validation';

export default function Login() {
  const { login, isDemoConfigured } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const fromLoc = location.state?.from;
  const requestedRedirect = fromLoc
    ? `${fromLoc.pathname || ''}${fromLoc.search || ''}${fromLoc.hash || ''}`
    : null;
  const showDemoHint = Boolean(location.state?.showDemoHint);

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [errors, setErrors] = useState({});
  const [apiError, setApiError] = useState('');
  const [infoMessage] = useState(location.state?.infoMessage || '');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleEmailLogin = async (event) => {
    event.preventDefault();
    if (isSubmitting) return;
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

  return (
    <AuthLayout
      badge="CricketHub Account"
      visualTitle="Welcome back to the crease."
      visualSubtitle="Sign in with your email and password to check fixtures, squads, tournaments, and live scores."
      title="Login to CricketHub"
      subtitle="Sign in with your email address and password."
    >
      {showDemoHint && !apiError && (
        <div className="auth-alert auth-alert--info" role="note">
          <Info size={18} className="auth-alert__icon" aria-hidden="true" />
          <span>Login or try the demo to continue.</span>
        </div>
      )}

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

      {isDemoConfigured && (
        <div style={{ marginBottom: '1rem' }}>
          <DemoLoginButton
            variant="primary"
            label="Continue as Demo User"
            redirectTo={requestedRedirect || '/dashboard'}
            className="auth-submit"
          />
          <div
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: '0.75rem',
              marginTop: '1rem',
              color: 'var(--text-muted)',
              fontSize: '0.82rem',
            }}
          >
            <span style={{ flex: 1, height: '1px', background: 'var(--border-subtle)' }} />
            <span>or sign in with email</span>
            <span style={{ flex: 1, height: '1px', background: 'var(--border-subtle)' }} />
          </div>
        </div>
      )}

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

      <div className="auth-card__footer">
        <div>
          New to CricketHub?{' '}
          <Link to="/register" className="auth-link">
            Create an account
          </Link>
        </div>
      </div>
    </AuthLayout>
  );
}
