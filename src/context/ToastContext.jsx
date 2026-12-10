import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { X } from 'lucide-react';

const ToastContext = createContext(null);

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([]);

  const dismissToast = useCallback((id) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const showToast = useCallback((message, type = 'success', durationMs = 3500) => {
    const id = `${Date.now()}_${Math.random().toString(36).slice(2, 7)}`;
    setToasts((prev) => [...prev.slice(-3), { id, message, type }]);
    if (durationMs > 0) {
      setTimeout(() => dismissToast(id), durationMs);
    }
  }, [dismissToast]);

  useEffect(() => {
    if (typeof window === 'undefined') return undefined;
    const handleForbidden = (event) => {
      const msg = event?.detail?.message || 'You do not have permission to perform this action.';
      showToast(msg, 'error', 4500);
    };
    window.addEventListener('crickethub:forbidden', handleForbidden);
    return () => window.removeEventListener('crickethub:forbidden', handleForbidden);
  }, [showToast]);

  return (
    <ToastContext.Provider value={{ showToast, dismissToast }}>
      {children}
      {toasts.length > 0 && (
        <div className="ch-toast-stack" aria-live="polite">
          {toasts.map((t) => (
            <div
              key={t.id}
              className={`ch-toast ${t.type === 'error' ? 'ch-toast--error' : ''}`}
              role="status"
            >
              <span>{t.message}</span>
              <button
                type="button"
                aria-label="Dismiss notification"
                onClick={() => dismissToast(t.id)}
                style={{ color: 'inherit', display: 'inline-flex' }}
              >
                <X size={15} />
              </button>
            </div>
          ))}
        </div>
      )}
    </ToastContext.Provider>
  );
}

export function useToast() {
  return useContext(ToastContext);
}
