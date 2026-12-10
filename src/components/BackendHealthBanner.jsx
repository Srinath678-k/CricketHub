import { useCallback, useEffect, useState } from 'react';
import { AlertCircle, Info, Loader2, RefreshCw } from 'lucide-react';
import { IS_BACKEND_CONFIGURED, checkBackendHealth } from '../services/apiClient';

export default function BackendHealthBanner() {
  const [offline, setOffline] = useState(false);
  const [waking, setWaking] = useState(false);
  const [retrying, setRetrying] = useState(false);

  const runHealthCheck = useCallback(async () => {
    if (!IS_BACKEND_CONFIGURED) return;
    setRetrying(true);
    try {
      await checkBackendHealth();
      setOffline(false);
      setWaking(false);
    } catch {
      setOffline(true);
    } finally {
      setRetrying(false);
    }
  }, []);

  useEffect(() => {
    if (!IS_BACKEND_CONFIGURED) return undefined;

    let active = true;
    const slowTimer = window.setTimeout(() => {
      if (active) setWaking(true);
    }, 2500);

    checkBackendHealth()
      .then(() => {
        if (active) {
          setOffline(false);
          setWaking(false);
        }
      })
      .catch(() => {
        if (active) {
          setOffline(true);
          setWaking(false);
        }
      })
      .finally(() => {
        window.clearTimeout(slowTimer);
      });

    const onWaking = (event) => {
      if (active) setWaking(Boolean(event.detail?.waking));
    };
    window.addEventListener('crickethub:server-waking', onWaking);

    return () => {
      active = false;
      window.clearTimeout(slowTimer);
      window.removeEventListener('crickethub:server-waking', onWaking);
    };
  }, []);

  if (!IS_BACKEND_CONFIGURED) {
    return (
      <div
        className="auth-alert auth-alert--info"
        role="note"
        style={{ margin: '0.75rem auto', maxWidth: '1160px' }}
      >
        <Info size={18} className="auth-alert__icon" />
        <span>
          Static preview mode: no production backend URL (<code>VITE_API_BASE_URL</code>) is configured. Set <code>VITE_API_BASE_URL</code> to connect your deployed Spring Boot + MySQL API.
        </span>
      </div>
    );
  }

  if (waking && !offline) {
    return (
      <div
        className="auth-alert auth-alert--info"
        role="status"
        style={{ margin: '0.75rem auto', maxWidth: '1160px' }}
      >
        <Loader2 size={18} className="auth-alert__icon spin" aria-hidden="true" />
        <span>
          Server is waking up (free hosting). Retrying automatically — first request may take up to 30 seconds.
        </span>
      </div>
    );
  }

  if (!offline) return null;

  return (
    <div
      className="auth-alert auth-alert--error"
      role="alert"
      style={{ margin: '0.75rem auto', maxWidth: '1160px', justifyContent: 'space-between', flexWrap: 'wrap', gap: '0.75rem' }}
    >
      <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem' }}>
        <AlertCircle size={18} className="auth-alert__icon" />
        <span>
          Unable to reach the CricketHub server. It may still be waking up on free hosting — please retry in a moment.
        </span>
      </div>
      <button
        type="button"
        className="btn btn-secondary btn-sm"
        onClick={runHealthCheck}
        disabled={retrying}
      >
        <RefreshCw size={14} /> {retrying ? 'Retrying...' : 'Retry'}
      </button>
    </div>
  );
}
