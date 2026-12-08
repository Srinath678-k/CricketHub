import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { AlertCircle, ArrowLeft, CheckCircle2, KeyRound, ShieldCheck } from 'lucide-react';
import AuthLayout from '../components/AuthLayout';
import FormInput from '../components/FormInput';
import PasswordInput from '../components/PasswordInput';
import { resetPasswordApi } from '../services/api/authApi';

export default function ResetPassword() {
  const [searchParams] = useSearchParams();
  const [token, setToken] = useState(searchParams.get('token') || '');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [errors, setErrors] = useState({});
  const [status, setStatus] = useState(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    const nextErrors = {
      token: token.trim() ? '' : 'Reset token is required.',
      newPassword:
        newPassword.length >= 8 ? '' : 'Password must be at least 8 characters.',
      confirmPassword:
        confirmPassword === newPassword ? '' : 'Passwords do not match.',
    };
    setErrors(nextErrors);
    if (Object.values(nextErrors).some(Boolean)) return;

    setIsSubmitting(true);
    setStatus(null);
    try {
      const res = await resetPasswordApi({
        token: token.trim(),
        newPassword,
        confirmPassword,
      });
      setStatus({
        ok: true,
        message: res?.message || 'Password updated successfully. You can now sign in.',
      });
    } catch (error) {
      setStatus({
        ok: false,
        message:
          error?.response?.data?.message ||
          'Reset token is invalid or has expired.',
      });
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <AuthLayout
      badge="Password Reset"
      visualTitle="Choose a fresh password."
      visualSubtitle="Set a new password for your CricketHub account using your secure reset token."
      title="Reset Your Password"
      subtitle="Enter your new password below."
    >
      {status && (
        <div
          className={`auth-alert ${status.ok ? 'auth-alert--info' : 'auth-alert--error'}`}
          role="status"
        >
          {status.ok ? (
            <CheckCircle2 size={18} className="auth-alert__icon" aria-hidden="true" />
          ) : (
            <AlertCircle size={18} className="auth-alert__icon" aria-hidden="true" />
          )}
          <span>{status.message}</span>
        </div>
      )}

      <form className="auth-form" onSubmit={handleSubmit} noValidate>
        {!searchParams.get('token') && (
          <FormInput
            id="reset-token"
            name="token"
            type="text"
            label="Reset Token"
            placeholder="Paste reset token from your email"
            icon={KeyRound}
            value={token}
            onChange={(e) => {
              setToken(e.target.value);
              if (errors.token) setErrors((prev) => ({ ...prev, token: '' }));
            }}
            error={errors.token}
            required
          />
        )}

        <PasswordInput
          id="reset-new-password"
          name="newPassword"
          label="New Password"
          placeholder="Minimum 8 characters"
          autoComplete="new-password"
          value={newPassword}
          onChange={(e) => {
            setNewPassword(e.target.value);
            if (errors.newPassword) setErrors((prev) => ({ ...prev, newPassword: '' }));
          }}
          error={errors.newPassword}
          required
        />

        <PasswordInput
          id="reset-confirm-password"
          name="confirmPassword"
          label="Confirm New Password"
          placeholder="Re-enter your new password"
          autoComplete="new-password"
          value={confirmPassword}
          onChange={(e) => {
            setConfirmPassword(e.target.value);
            if (errors.confirmPassword) {
              setErrors((prev) => ({ ...prev, confirmPassword: '' }));
            }
          }}
          error={errors.confirmPassword}
          required
        />

        <button
          type="submit"
          className="btn btn-primary btn-lg auth-submit"
          disabled={isSubmitting}
        >
          <ShieldCheck size={18} />
          {isSubmitting ? 'Updating Password...' : 'Reset Password'}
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
