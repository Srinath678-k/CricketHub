import { useEffect, useState } from 'react';
import { AlertCircle } from 'lucide-react';
import { checkBackendHealth } from '../services/apiClient';

export default function BackendHealthBanner() {
  const [offline, setOffline] = useState(false);

  useEffect(() => {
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
