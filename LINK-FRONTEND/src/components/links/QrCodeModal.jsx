import { useEffect, useState } from 'react';
import { Download, X } from 'lucide-react';
import { urlService } from '../../services/urlService';
import { useToast } from '../../hooks/useToast';
import { extractErrorMessage } from '../../utils/formatters';
import { LoadingSpinner } from '../common/LoadingSpinner';

export function QrCodeModal({ link, onClose }) {
  const toast = useToast();
  const [qrState, setQrState] = useState({ linkId: null, url: '' });
  const [downloading, setDownloading] = useState(false);

  const loading = Boolean(link) && qrState.linkId !== link.id;
  const imageUrl = link && qrState.linkId === link.id ? qrState.url : '';

  useEffect(() => {
    if (!link) return undefined;
    let objectUrl = '';
    let cancelled = false;

    urlService
      .fetchQrBlob(link.id, { size: 320, download: false })
      .then((blob) => {
        if (cancelled) return;
        objectUrl = URL.createObjectURL(blob);
        setQrState({ linkId: link.id, url: objectUrl });
      })
      .catch((error) => {
        if (!cancelled) {
          setQrState({ linkId: link.id, url: '' });
          toast.error(extractErrorMessage(error, 'Could not load QR code preview.'));
        }
      });

    return () => {
      cancelled = true;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [link, toast]);

  if (!link) return null;

  const handleDownload = async () => {
    setDownloading(true);
    try {
      const blob = await urlService.fetchQrBlob(link.id, { size: 600, download: true });
      const url = URL.createObjectURL(blob);
      const anchor = document.createElement('a');
      anchor.href = url;
      anchor.download = `linktrack-${link.shortCode}.png`;
      document.body.appendChild(anchor);
      anchor.click();
      document.body.removeChild(anchor);
      URL.revokeObjectURL(url);
      toast.success('QR code PNG downloaded');
    } catch (error) {
      toast.error(extractErrorMessage(error, 'Failed to download QR code.'));
    } finally {
      setDownloading(false);
    }
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="qr-modal-title">
      <div className="modal-panel" style={{ maxWidth: 400 }}>
        <div className="card-header">
          <h3 id="qr-modal-title" className="card-title">QR Code — /{link.shortCode}</h3>
          <button type="button" className="btn btn-ghost btn-sm" onClick={onClose} aria-label="Close">
            <X size={18} />
          </button>
        </div>
        <div className="card-body" style={{ textAlign: 'center' }}>
          {loading ? (
            <LoadingSpinner label="Generating QR code..." />
          ) : imageUrl ? (
            <img
              src={imageUrl}
              alt={`QR code for ${link.shortUrl}`}
              style={{
                width: 240,
                height: 240,
                border: '1px solid var(--border-color)',
                borderRadius: 'var(--radius-md)',
                padding: 8,
                background: '#fff',
              }}
            />
          ) : (
            <p style={{ color: 'var(--text-muted)' }}>QR preview unavailable.</p>
          )}
          <div className="mono-link" style={{ marginTop: 12, wordBreak: 'break-all' }}>
            {link.shortUrl}
          </div>
          <div style={{ display: 'flex', justifyContent: 'center', gap: 10, marginTop: 20 }}>
            <button type="button" className="btn btn-secondary" onClick={onClose}>
              Close
            </button>
            <button
              type="button"
              className="btn btn-primary"
              onClick={handleDownload}
              disabled={downloading || loading}
            >
              <Download size={16} />
              <span>{downloading ? 'Downloading...' : 'Download PNG'}</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
