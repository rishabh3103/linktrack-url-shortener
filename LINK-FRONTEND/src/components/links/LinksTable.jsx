import { Link } from 'react-router-dom';
import {
  BarChart2,
  Copy,
  Edit3,
  ExternalLink,
  Power,
  QrCode,
  Trash2,
} from 'lucide-react';
import { StatusBadge } from '../common/StatusBadge';
import { copyToClipboard, formatDate, formatNumber } from '../../utils/formatters';
import { useToast } from '../../hooks/useToast';

export function LinksTable({
  links,
  onEdit,
  onQr,
  onToggleStatus,
  onDelete,
}) {
  const toast = useToast();

  const handleCopy = async (shortUrl) => {
    try {
      await copyToClipboard(shortUrl);
      toast.success('Short link copied to clipboard');
    } catch {
      toast.error('Unable to copy link');
    }
  };

  return (
    <div className="table-wrap">
      <table className="data-table">
        <thead>
          <tr>
            <th>Original URL</th>
            <th>Short URL</th>
            <th>Clicks</th>
            <th>Status</th>
            <th>Created</th>
            <th>Expires</th>
            <th style={{ textAlign: 'right' }}>Actions</th>
          </tr>
        </thead>
        <tbody>
          {links.map((link) => (
            <tr key={link.id}>
              <td>
                <div style={{ fontWeight: 500, marginBottom: 2 }}>
                  {link.title || 'Untitled link'}
                </div>
                <a
                  href={link.originalUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="truncate-url"
                  style={{ color: 'var(--text-secondary)', fontSize: 13 }}
                  title={link.originalUrl}
                >
                  {link.originalUrl}
                </a>
              </td>

              <td>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <a
                    href={link.shortUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="mono-link"
                  >
                    /{link.shortCode}
                  </a>
                  <a
                    href={link.shortUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    aria-label="Open short URL"
                    style={{ color: 'var(--text-muted)', display: 'inline-flex' }}
                  >
                    <ExternalLink size={13} />
                  </a>
                </div>
              </td>

              <td style={{ fontWeight: 600 }}>{formatNumber(link.totalClicks)}</td>

              <td>
                <StatusBadge active={link.active} expired={link.expired} />
              </td>

              <td style={{ color: 'var(--text-secondary)', whiteSpace: 'nowrap' }}>
                {formatDate(link.createdAt)}
              </td>

              <td style={{ color: 'var(--text-secondary)', whiteSpace: 'nowrap' }}>
                {link.expiresAt ? formatDate(link.expiresAt) : 'Never'}
              </td>

              <td>
                <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 4 }}>
                  <button
                    type="button"
                    className="btn btn-ghost btn-sm"
                    title="Copy short URL"
                    aria-label="Copy short URL"
                    onClick={() => handleCopy(link.shortUrl)}
                  >
                    <Copy size={15} />
                  </button>
                  <Link
                    to={`/links/${link.id}`}
                    className="btn btn-ghost btn-sm"
                    title="View analytics"
                    aria-label="View analytics"
                  >
                    <BarChart2 size={15} />
                  </Link>
                  <button
                    type="button"
                    className="btn btn-ghost btn-sm"
                    title="QR code"
                    aria-label="QR code"
                    onClick={() => onQr(link)}
                  >
                    <QrCode size={15} />
                  </button>
                  <button
                    type="button"
                    className="btn btn-ghost btn-sm"
                    title="Edit link"
                    aria-label="Edit link"
                    onClick={() => onEdit(link)}
                  >
                    <Edit3 size={15} />
                  </button>
                  <button
                    type="button"
                    className="btn btn-ghost btn-sm"
                    title={link.active ? 'Disable link' : 'Activate link'}
                    aria-label={link.active ? 'Disable link' : 'Activate link'}
                    onClick={() => onToggleStatus(link)}
                  >
                    <Power size={15} color={link.active ? 'var(--success)' : 'var(--text-muted)'} />
                  </button>
                  <button
                    type="button"
                    className="btn btn-ghost btn-sm"
                    title="Delete link"
                    aria-label="Delete link"
                    onClick={() => onDelete(link)}
                    style={{ color: 'var(--danger)' }}
                  >
                    <Trash2 size={15} />
                  </button>
                </div>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
