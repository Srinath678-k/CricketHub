import { useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, ArrowLeft, CheckCircle2, Mail, Send } from 'lucide-react';
import AuthLayout from '../components/AuthLayout';
import FormInput from '../components/FormInput';
import { forgotPasswordApi } from '../services/api/authApi';
import { validateEmail } from '../utils/validation';

export default function ForgotPassword() {
  const [email, setEmail] = useState('');
  const [errors, setErrors] = useState({});
  const [apiError, setApiError] = useState('');
  const [infoMessage, setInfoMessage] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleRequestPasswordReset = async (event) => {
    event.preventDefault();
    if (isSubmitting) return;
    const emailErr = validateEmail(email);
    if (emailErr) {
      setErrors({ email: emailErr });
      setApiError('');
      return;
    }
    setErrors({});
    setApiError('');
    setInfoMessage('');
    setIsSubmitting(true);
    try {
      const res = await forgotPasswordApi(email.trim());
      setInfoMessage(res?.message || 'If an account exists for that email, a password reset link has been sent.');
    } catch (err) {
      setApiError(err.normalizedMessage || 'Unable to process password reset request.');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <AuthLayout
      badge="Password Recovery"
      visualTitle="Reset your password securely."
      visualSubtitle="Request a password reset link for your registered CricketHub email address."
      title="Account Recovery"
      subtitle="Enter your email address to receive a password reset link."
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

      <div className="auth-card__footer">
        <Link to="/login" className="auth-link" style={{ display: 'inline-flex', alignItems: 'center', gap: '0.35rem' }}>
          <ArrowLeft size={15} /> Back to Sign In
        </Link>
      </div>
    </AuthLayout>
  );
}
