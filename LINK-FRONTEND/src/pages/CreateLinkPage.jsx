import { useState } from 'react';
import { Link } from 'react-router-dom';
import { BarChart2, Check, Copy, ExternalLink, QrCode } from 'lucide-react';
import { CreateLinkForm } from '../components/links/CreateLinkForm';
import { QrCodeModal } from '../components/links/QrCodeModal';
import { copyToClipboard } from '../utils/formatters';
import { useToast } from '../hooks/useToast';

export function CreateLinkPage() {
  const toast = useToast();
  const [createdLink, setCreatedLink] = useState(null);
  const [copied, setCopied] = useState(false);
  const [showQr, setShowQr] = useState(false);

  const handleCopy = async () => {
    if (!createdLink) return;
    await copyToClipboard(createdLink.shortUrl);
    setCopied(true);
    toast.success('Short link copied!');
    window.setTimeout(() => setCopied(false), 2000);
  };

  return (
    <div style={{ maxWidth: 720 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Create Short Link</h1>
          <p className="page-subtitle">Shorten a long destination URL with an optional custom alias and expiration.</p>
        </div>
      </div>

      {createdLink && (
        <div className="card" style={{ marginBottom: 24, borderColor: 'var(--primary-border)', background: 'var(--primary-soft)' }}>
          <div className="card-body" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 14 }}>
            <div>
              <div style={{ fontSize: 12.5, fontWeight: 600, color: 'var(--primary)', marginBottom: 4 }}>
                SHORT LINK READY
              </div>
              <a
                href={createdLink.shortUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="mono-link"
                style={{ fontSize: 16 }}
              >
                {createdLink.shortUrl}
              </a>
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <button type="button" className="btn btn-primary btn-sm" onClick={handleCopy}>
                {copied ? <Check size={15} /> : <Copy size={15} />}
                <span>{copied ? 'Copied' : 'Copy'}</span>
              </button>
              <a href={createdLink.shortUrl} target="_blank" rel="noopener noreferrer" className="btn btn-secondary btn-sm">
                <ExternalLink size={15} /> Open
              </a>
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => setShowQr(true)}>
                <QrCode size={15} /> QR Code
              </button>
              <Link to={`/links/${createdLink.id}`} className="btn btn-secondary btn-sm">
                <BarChart2 size={15} /> Analytics
              </Link>
            </div>
          </div>
        </div>
      )}

      <div className="card">
        <div className="card-body">
          <CreateLinkForm onCreated={setCreatedLink} />
        </div>
      </div>

      {showQr && createdLink && (
        <QrCodeModal link={createdLink} onClose={() => setShowQr(false)} />
      )}
    </div>
  );
}
