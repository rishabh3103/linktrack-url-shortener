import { Link } from 'react-router-dom';
import { BarChart2, Copy } from 'lucide-react';
import { StatusBadge } from '../common/StatusBadge';
import { copyToClipboard, formatNumber } from '../../utils/formatters';
import { useToast } from '../../hooks/useToast';

export function TopLinksCard({ links = [] }) {
  const toast = useToast();

  const handleCopy = async (shortUrl) => {
    try {
      await copyToClipboard(shortUrl);
      toast.success('Short link copied');
    } catch {
      toast.error('Failed to copy');
    }
  };

  return (
    <div className="card">
      <div className="card-header">
        <h3 className="card-title">Top Performing Links</h3>
        <Link to="/links" style={{ fontSize: 13, color: 'var(--primary)', fontWeight: 600 }}>
          View all
        </Link>
      </div>
      <div className="card-body" style={{ padding: 0 }}>
        {links.length === 0 ? (
          <div style={{ padding: 32, textAlign: 'center', color: 'var(--text-muted)', fontSize: 14 }}>
            Create your first short link to see performance metrics here.
          </div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Link</th>
                  <th>Status</th>
                  <th>Clicks</th>
                  <th style={{ textAlign: 'right' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {links.map((item) => (
                  <tr key={item.id}>
                    <td>
                      <div style={{ fontWeight: 500 }}>{item.title || `/${item.shortCode}`}</div>
                      <div className="truncate-url" style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>
                        {item.shortUrl}
                      </div>
                    </td>
                    <td>
                      <StatusBadge active={item.active} expired={item.expired} />
                    </td>
                    <td style={{ fontWeight: 600 }}>{formatNumber(item.totalClicks)}</td>
                    <td style={{ textAlign: 'right' }}>
                      <div style={{ display: 'inline-flex', gap: 4 }}>
                        <button
                          type="button"
                          className="btn btn-ghost btn-sm"
                          onClick={() => handleCopy(item.shortUrl)}
                          title="Copy link"
                        >
                          <Copy size={14} />
                        </button>
                        <Link to={`/links/${item.id}`} className="btn btn-ghost btn-sm" title="Analytics">
                          <BarChart2 size={14} />
                        </Link>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
