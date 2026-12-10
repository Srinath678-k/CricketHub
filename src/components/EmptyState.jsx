import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import DemoLoginButton from './DemoLoginButton';
import '../styles/components.css';

export default function EmptyState({
  icon: Icon,
  title,
  reason,
  primaryAction,
  secondaryAction,
}) {
  const { isAuthenticated } = useAuth();

  return (
    <div className="empty-state" role="status">
      {Icon && (
        <div className="empty-state__icon" aria-hidden="true">
          <Icon size={28} />
        </div>
      )}
      <h2 className="empty-state__title">{title}</h2>
      {reason && <p className="empty-state__desc">{reason}</p>}
      {(primaryAction || secondaryAction || !isAuthenticated) && (
        <div className="empty-state__actions">
          {primaryAction &&
            (primaryAction.to ? (
              <Link to={primaryAction.to} className="btn btn-primary">
                {primaryAction.label}
              </Link>
            ) : (
              <button
                type="button"
                className="btn btn-primary"
                onClick={primaryAction.onClick}
              >
                {primaryAction.label}
              </button>
            ))}

          {secondaryAction &&
            (secondaryAction.to ? (
              <Link to={secondaryAction.to} className="btn btn-secondary">
                {secondaryAction.label}
              </Link>
            ) : (
              <button
                type="button"
                className="btn btn-secondary"
                onClick={secondaryAction.onClick}
              >
                {secondaryAction.label}
              </button>
            ))}

          {!isAuthenticated && (
            <DemoLoginButton variant="outline" label="Try Demo Account" />
          )}
        </div>
      )}
    </div>
  );
}
