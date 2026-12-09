import { useState } from 'react';
import { Link2, Sparkles } from 'lucide-react';
import { urlService } from '../../services/urlService';
import { useToast } from '../../hooks/useToast';
import {
  extractErrorMessage,
  extractValidationErrors,
  isValidHttpUrl,
} from '../../utils/formatters';

export function CreateLinkForm({ onCreated, submitLabel = 'Create Short Link' }) {
  const toast = useToast();
  const [originalUrl, setOriginalUrl] = useState('');
  const [customAlias, setCustomAlias] = useState('');
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [expiresAt, setExpiresAt] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [fieldErrors, setFieldErrors] = useState({});

  const validateClient = () => {
    const errors = {};
    if (!originalUrl.trim()) {
      errors.originalUrl = 'Destination URL is required.';
    } else if (!isValidHttpUrl(originalUrl)) {
      errors.originalUrl = 'Enter a valid http:// or https:// URL.';
    }
    if (customAlias.trim() && !/^[a-zA-Z0-9_-]{3,64}$/.test(customAlias.trim())) {
      errors.customAlias = 'Use 3–64 letters, numbers, hyphens, or underscores.';
    }
    if (expiresAt) {
      const parsed = new Date(expiresAt);
      if (Number.isNaN(parsed.getTime()) || parsed <= new Date()) {
        errors.expiresAt = 'Expiration date must be in the future.';
      }
    }
    setFieldErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!validateClient()) return;

    setSubmitting(true);
    try {
      const payload = {
        originalUrl: originalUrl.trim(),
        customAlias: customAlias.trim() || null,
        title: title.trim() || null,
        description: description.trim() || null,
        expiresAt: expiresAt ? new Date(expiresAt).toISOString() : null,
      };
      const created = await urlService.createUrl(payload);
      toast.success('Short link created!');
      setOriginalUrl('');
      setCustomAlias('');
      setTitle('');
      setDescription('');
      setExpiresAt('');
      setFieldErrors({});
      if (onCreated) onCreated(created);
    } catch (error) {
      const serverErrors = extractValidationErrors(error);
      if (Object.keys(serverErrors).length > 0) {
        setFieldErrors(serverErrors);
      }
      toast.error(extractErrorMessage(error, 'Failed to create short link.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} noValidate>
      <div className="form-group">
        <label htmlFor="originalUrl" className="form-label">Destination URL *</label>
        <input
          id="originalUrl"
          type="url"
          className="form-input"
          placeholder="https://example.com/products/electronics/smartphones"
          value={originalUrl}
          onChange={(e) => setOriginalUrl(e.target.value)}
          required
        />
        {fieldErrors.originalUrl && <div className="form-error">{fieldErrors.originalUrl}</div>}
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 16 }}>
        <div className="form-group">
          <label htmlFor="customAlias" className="form-label">Custom Alias (optional)</label>
          <input
            id="customAlias"
            type="text"
            className="form-input"
            placeholder="my-store"
            value={customAlias}
            onChange={(e) => setCustomAlias(e.target.value)}
          />
          <div className="form-hint">Leave blank to auto-generate a 7-character code.</div>
          {fieldErrors.customAlias && <div className="form-error">{fieldErrors.customAlias}</div>}
        </div>

        <div className="form-group">
          <label htmlFor="expiresAt" className="form-label">Expiration Date (optional)</label>
          <input
            id="expiresAt"
            type="datetime-local"
            className="form-input"
            value={expiresAt}
            onChange={(e) => setExpiresAt(e.target.value)}
          />
          {fieldErrors.expiresAt && <div className="form-error">{fieldErrors.expiresAt}</div>}
        </div>
      </div>

      <div className="form-group">
        <label htmlFor="title" className="form-label">Title (optional)</label>
        <input
          id="title"
          type="text"
          className="form-input"
          placeholder="Summer Electronics Campaign"
          maxLength={150}
          value={title}
          onChange={(e) => setTitle(e.target.value)}
        />
        {fieldErrors.title && <div className="form-error">{fieldErrors.title}</div>}
      </div>

      <div className="form-group">
        <label htmlFor="description" className="form-label">Description (optional)</label>
        <textarea
          id="description"
          className="form-textarea"
          rows={2}
          maxLength={500}
          placeholder="Optional internal note about where this link is shared"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
        />
        {fieldErrors.description && <div className="form-error">{fieldErrors.description}</div>}
      </div>

      <button type="submit" className="btn btn-primary" disabled={submitting}>
        {customAlias.trim() ? <Link2 size={16} /> : <Sparkles size={16} />}
        <span>{submitting ? 'Creating...' : submitLabel}</span>
      </button>
    </form>
  );
}
