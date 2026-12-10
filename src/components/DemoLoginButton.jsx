import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Sparkles } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function DemoLoginButton({
  variant = 'primary',
  label = 'Continue as Demo User',
  redirectTo = '/dashboard',
  className = '',
  style,
  onSuccess,
}) {
  const { isAuthenticated, isDemoConfigured, loginAsDemo } = useAuth();
  const navigate = useNavigate();
  const [submitting, setSubmitting] = useState(false);
  const [serverWaking, setServerWaking] = useState(false);

  useEffect(() => {
    const onWaking = (event) => {
      setServerWaking(Boolean(event.detail?.waking));
    };
    window.addEventListener('crickethub:server-waking', onWaking);
    return () => window.removeEventListener('crickethub:server-waking', onWaking);
  }, []);

  if (!isDemoConfigured || isAuthenticated) {
    return null;
  }

  const handleClick = async () => {
    if (submitting) return;
    setSubmitting(true);
    const result = await loginAsDemo();
    setSubmitting(false);
    if (result.ok) {
      if (onSuccess) onSuccess(result);
      navigate(redirectTo || '/dashboard', { replace: true });
    }
  };

  const variantClass =
    variant === 'link'
      ? 'footer__link'
      : variant === 'small'
        ? 'btn btn-secondary btn-sm'
        : variant === 'outline'
          ? 'btn btn-secondary btn-lg'
          : 'btn btn-primary btn-lg';

  return (
    <>
      <button
        type="button"
        className={`${variantClass} ${className}`.trim()}
        style={variant === 'link' ? { background: 'none', border: 'none', padding: 0, cursor: 'pointer', textAlign: 'left', ...style } : style}
        onClick={handleClick}
        disabled={submitting}
      >
        {variant !== 'link' && <Sparkles size={variant === 'small' ? 14 : 18} aria-hidden="true" />}
        {submitting ? 'Signing in…' : label}
      </button>
      {submitting && serverWaking && (
        <p className="team-card__summary" style={{ fontSize: '0.8rem', marginTop: '0.35rem' }}>
          Server is waking up (free hosting)… please wait.
        </p>
      )}
    </>
  );
}
