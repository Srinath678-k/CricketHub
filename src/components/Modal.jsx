import { useEffect } from 'react';
import { X } from 'lucide-react';
import '../styles/components.css';

export default function Modal({ isOpen, onClose, title, children, footer = null }) {
  useEffect(() => {
    if (!isOpen) return undefined;
    const handleKey = (event) => {
      if (event.key === 'Escape') {
        onClose?.();
      }
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  return (
    <div
      className="ch-modal-backdrop"
      role="presentation"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose?.();
      }}
    >
      <div className="ch-modal" role="dialog" aria-modal="true" aria-label={title}>
        <div className="ch-modal__header">
          <h2 className="ch-modal__title">{title}</h2>
          <button
            type="button"
            className="ch-modal__close"
            onClick={onClose}
            aria-label="Close modal"
          >
            <X size={18} />
          </button>
        </div>

        <div className="ch-modal__body">{children}</div>

        {footer && <div className="ch-modal__footer">{footer}</div>}
      </div>
    </div>
  );
}
