import { useEffect, useState } from 'react';
import { AlertCircle, Info } from 'lucide-react';
import { IS_BACKEND_CONFIGURED, checkBackendHealth } from '../services/apiClient';

export default function BackendHealthBanner() {
  const [offline, setOffline] = useState(false);

  useEffect(() => {
    if (!IS_BACKEND_CONFIGURED) {
      return undefined;
    }
    let active = true;
    checkBackendHealth()
      .then(() => {
        if (active) setOffline(false);
      })
      .catch(() => {
        if (active) setOffline(true);
      });
    return () => {
      active = false;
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

  if (!offline) return null;

  return (
    <div
      className="auth-alert auth-alert--error"
      role="alert"
      style={{ margin: '0.75rem auto', maxWidth: '1160px' }}
    >
      <AlertCircle size={18} className="auth-alert__icon" />
      <span>
        Unable to reach the CricketHub server. Start the backend (port 8080) and make sure MySQL is running, then refresh.
      </span>
    </div>
  );
}
