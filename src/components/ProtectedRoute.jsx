import { useEffect } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function ProtectedRoute({ children, adminOnly = false }) {
  const { isAuthenticated, isAdmin, isLoading } = useAuth();
  const toast = useToast();
  const location = useLocation();

  useEffect(() => {
    if (!isLoading && isAuthenticated && adminOnly && !isAdmin) {
      toast?.showToast?.("You don't have access to this page.", 'error');
    }
  }, [isLoading, isAuthenticated, adminOnly, isAdmin, toast]);

  if (isLoading) {
    return (
      <section className="section">
        <div className="container" style={{ textAlign: 'center', paddingBlock: '4rem' }}>
          <p className="team-card__summary">Verifying session...</p>
        </div>
      </section>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location, showDemoHint: true }} replace />;
  }

  if (adminOnly && !isAdmin) {
    return <Navigate to="/dashboard" replace />;
  }

  return children;
}
