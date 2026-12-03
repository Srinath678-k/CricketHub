import { AlertCircle, CheckCircle2, Info, AlertTriangle } from 'lucide-react';
import '../styles/components.css';

const ICON_MAP = {
  error: AlertCircle,
  success: CheckCircle2,
  warning: AlertTriangle,
  info: Info,
};

export default function Alert({ type = 'info', children }) {
  if (!children) return null;
  const Icon = ICON_MAP[type] || Info;
  const role = type === 'error' ? 'alert' : 'status';

  return (
    <div className={`ch-alert ch-alert--${type}`} role={role}>
      <Icon size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
      <div>{children}</div>
    </div>
  );
}
