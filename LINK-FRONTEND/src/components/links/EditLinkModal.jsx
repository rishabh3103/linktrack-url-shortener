import { useState } from 'react';
import { X } from 'lucide-react';
import { urlService } from '../../services/urlService';
import { useToast } from '../../hooks/useToast';
import {
  extractErrorMessage,
  extractValidationErrors,
  isValidHttpUrl,
  toLocalDateTimeInput,
} from '../../utils/formatters';

export function EditLinkModal({ link, onClose, onSaved }) {
  const toast = useToast();
  const [originalUrl, setOriginalUrl] = useState(link?.originalUrl || '');
  const [title, setTitle] = useState(link?.title || '');
  const [description, setDescription] = useState(link?.description || '');
  const [expiresAt, setExpiresAt] = useState(toLocalDateTimeInput(link?.expiresAt));
  const [clearExpiration, setClearExpiration] = useState(false);
  const [active, setActive] = useState(Boolean(link?.active));
  const [saving, setSaving] = useState(false);
  const [fieldErrors, setFieldErrors] = useState({});

  if (!link) return null;

  const handleSubmit = async (event) => {
    event.preventDefault();
    const errors = {};
    if (!isValidHttpUrl(originalUrl)) {
      errors.originalUrl = 'Enter a valid http:// or https:// URL.';
    }
    if (!clearExpiration && expiresAt) {
      const parsed = new Date(expiresAt);
      if (Number.isNaN(parsed.getTime()) || parsed <= new Date()) {
        errors.expiresAt = 'Expiration date must be in the future.';
      }
    }
    setFieldErrors(errors);
    if (Object.keys(errors).length > 0) return;

    setSaving(true);
    try {
      const updated = await urlService.updateUrl(link.id, {
        originalUrl: originalUrl.trim(),
        title: title.trim(),
        description: description.trim(),
        clearExpiration,
        expiresAt: !clearExpiration && expiresAt ? new Date(expiresAt).toISOString() : null,
        active,
      });
      toast.success('Link updated successfully');
      onSaved(updated);
      onClose();
    } catch (error) {
      const serverErrors = extractValidationErrors(error);
      if (Object.keys(serverErrors).length > 0) setFieldErrors(serverErrors);
      toast.error(extractErrorMessage(error, 'Failed to update link.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="edit-link-title">
      <div className="modal-panel">
        <div className="card-header">
          <h3 id="edit-link-title" className="card-title">Edit Link /{link.shortCode}</h3>
          <button type="button" className="btn btn-ghost btn-sm" onClick={onClose} aria-label="Close">
            <X size={18} />
          </button>
        </div>

        <form className="card-body" onSubmit={handleSubmit}>
          <div className="form-group">
            <label htmlFor="edit-originalUrl" className="form-label">Destination URL</label>
            <input
              id="edit-originalUrl"
              type="url"
              className="form-input"
              value={originalUrl}
              onChange={(e) => setOriginalUrl(e.target.value)}
              required
            />
            {fieldErrors.originalUrl && <div className="form-error">{fieldErrors.originalUrl}</div>}
          </div>

          <div className="form-group">
            <label htmlFor="edit-title" className="form-label">Title</label>
            <input
              id="edit-title"
              type="text"
              className="form-input"
              maxLength={150}
              value={title}
              onChange={(e) => setTitle(e.target.value)}
            />
          </div>

          <div className="form-group">
            <label htmlFor="edit-description" className="form-label">Description</label>
            <textarea
              id="edit-description"
              className="form-textarea"
              rows={2}
              maxLength={500}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
            />
          </div>

          <div className="form-group">
            <label htmlFor="edit-expiresAt" className="form-label">Expiration Date</label>
            <input
              id="edit-expiresAt"
              type="datetime-local"
              className="form-input"
              disabled={clearExpiration}
              value={clearExpiration ? '' : expiresAt}
              onChange={(e) => setExpiresAt(e.target.value)}
            />
            {fieldErrors.expiresAt && <div className="form-error">{fieldErrors.expiresAt}</div>}
            <label style={{ display: 'flex', alignItems: 'center', gap: 8, marginTop: 8, fontSize: 13 }}>
              <input
                type="checkbox"
                checked={clearExpiration}
                onChange={(e) => setClearExpiration(e.target.checked)}
              />
              Remove expiration date
            </label>
          </div>

          <div className="form-group">
            <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 13.5, fontWeight: 500 }}>
              <input
                type="checkbox"
                checked={active}
                onChange={(e) => setActive(e.target.checked)}
              />
              Link is active (redirects visitors)
            </label>
          </div>

          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
            <button type="button" className="btn btn-secondary" onClick={onClose} disabled={saving}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? 'Saving...' : 'Save Changes'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
