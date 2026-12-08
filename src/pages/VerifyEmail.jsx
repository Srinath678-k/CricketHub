import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { AlertCircle, ArrowLeft, CheckCircle2, Mail, Send, ShieldCheck } from 'lucide-react';
import AuthLayout from '../components/AuthLayout';
import FormInput from '../components/FormInput';
import { resendVerificationApi, verifyEmailApi } from '../services/api/authApi';
import { validateEmail } from '../utils/validation';

export default function VerifyEmail() {
  const [searchParams] = useSearchParams();
  const token = searchParams.get('token') || '';

  const [verifying, setVerifying] = useState(Boolean(token));
  const [verifyStatus, setVerifyStatus] = useState(null); // { ok, message }
  const [email, setEmail] = useState('');
  const [emailError, setEmailError] = useState('');
  const [resendResult, setResendResult] = useState(null);
  const [isSending, setIsSending] = useState(false);

  useEffect(() => {
    if (!token) return;
    let active = true;
    setVerifying(true);
    verifyEmailApi(token)
      .then((res) => {
        if (!active) return;
        setVerifyStatus({
          ok: true,
          message: res?.message || 'Your email has been verified.',
        });
      })
      .catch((err) => {
        if (!active) return;
        setVerifyStatus({
          ok: false,
          message:
            err?.response?.data?.message ||
            'Verification link is invalid or has expired.',
        });
      })
      .finally(() => {
        if (active) setVerifying(false);
      });
    return () => {
      active = false;
    };
  }, [token]);

  const handleResend = async (e) => {
    e.preventDefault();
    const err = validateEmail(email);
    setEmailError(err);
    if (err) return;

    setIsSending(true);
    setResendResult(null);
    try {
      const res = await resendVerificationApi(email.trim());
      const payload = res?.data || {};
      setResendResult({
        ok: true,
        smtpConfigured: payload.smtpConfigured,
        emailSent: payload.emailSent,
        message: payload.message || res?.message || 'Verification request processed.',
      });
    } catch (error) {
      setResendResult({
        ok: false,
        message:
          error?.response?.data?.message || 'Unable to process verification email request.',
      });
    } finally {
      setIsSending(false);
    }
  };

  return (
    <AuthLayout
      badge="Email Verification"
      visualTitle="Verify your CricketHub email."
      visualSubtitle="Confirm your email address to secure your account and receive password reset links."
      title="Email Verification"
      subtitle="Verify an email link or request a fresh verification email."
    >
      {verifying && (
        <div className="auth-alert auth-alert--info" role="status">
          <ShieldCheck size={18} className="auth-alert__icon" aria-hidden="true" />
          <span>Verifying your email token...</span>
        </div>
      )}

      {verifyStatus && (
        <div
          className={`auth-alert ${verifyStatus.ok ? 'auth-alert--info' : 'auth-alert--error'}`}
          role="status"
        >
          {verifyStatus.ok ? (
            <CheckCircle2 size={18} className="auth-alert__icon" aria-hidden="true" />
          ) : (
            <AlertCircle size={18} className="auth-alert__icon" aria-hidden="true" />
          )}
          <span>{verifyStatus.message}</span>
        </div>
      )}

      {resendResult && (
        <div
          className={`auth-alert ${resendResult.ok ? 'auth-alert--info' : 'auth-alert--error'}`}
          role="status"
        >
          {resendResult.ok ? (
            <CheckCircle2 size={18} className="auth-alert__icon" aria-hidden="true" />
          ) : (
            <AlertCircle size={18} className="auth-alert__icon" aria-hidden="true" />
          )}
          <span>{resendResult.message}</span>
        </div>
      )}

      <form className="auth-form" onSubmit={handleResend} noValidate>
        <FormInput
          id="verify-email-input"
          name="email"
          type="email"
          label="Account Email"
          placeholder="you@crickethub.com"
          autoComplete="email"
          icon={Mail}
          value={email}
          onChange={(e) => {
            setEmail(e.target.value);
            if (emailError) setEmailError('');
          }}
          error={emailError}
          required
        />

        <button
          type="submit"
          className="btn btn-primary btn-lg auth-submit"
          disabled={isSending}
        >
          <Send size={17} />
          {isSending ? 'Sending...' : 'Send Verification Email'}
        </button>
      </form>

      <div className="auth-card__footer">
        <Link to="/login" className="auth-link auth-back-link">
          <ArrowLeft size={16} />
          Back to Login
        </Link>
      </div>
    </AuthLayout>
  );
}
