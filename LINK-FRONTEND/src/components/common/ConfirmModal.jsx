import { X } from 'lucide-react';

export function ConfirmModal({
  open,
  title,
  message,
  confirmLabel = 'Confirm',
  confirmVariant = 'danger',
  loading = false,
  onConfirm,
  onCancel,
}) {
  if (!open) return null;

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="confirm-modal-title">
      <div className="modal-panel">
        <div className="card-header">
          <h3 id="confirm-modal-title" className="card-title">{title}</h3>
          <button type="button" className="btn btn-ghost btn-sm" onClick={onCancel} aria-label="Close modal">
            <X size={18} />
          </button>
        </div>
        <div className="card-body">
          <p style={{ margin: '0 0 20px', color: 'var(--text-secondary)', fontSize: 14 }}>{message}</p>
          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
            <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={loading}>
              Cancel
            </button>
            <button
              type="button"
              className={`btn btn-${confirmVariant}`}
              onClick={onConfirm}
              disabled={loading}
            >
              {loading ? 'Processing...' : confirmLabel}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
