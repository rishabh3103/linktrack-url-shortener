import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  Copy,
  Edit3,
  ExternalLink,
  MousePointerClick,
  Power,
  QrCode,
  Trash2,
  TrendingUp,
  Users,
} from 'lucide-react';
import { urlService } from '../services/urlService';
import { useToast } from '../hooks/useToast';
import { copyToClipboard, extractErrorMessage, formatDateTime, formatNumber } from '../utils/formatters';
import { LoadingSpinner } from '../components/common/LoadingSpinner';
import { StatusBadge } from '../components/common/StatusBadge';
import { ConfirmModal } from '../components/common/ConfirmModal';
import { KpiCard } from '../components/dashboard/KpiCard';
import { ClicksOverTimeChart } from '../components/analytics/ClicksOverTimeChart';
import { BreakdownChartCard } from '../components/analytics/BreakdownChartCard';
import { EditLinkModal } from '../components/links/EditLinkModal';
import { QrCodeModal } from '../components/links/QrCodeModal';

export function LinkDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const toast = useToast();

  const [range, setRange] = useState('30d');
  const [link, setLink] = useState(null);
  const [analytics, setAnalytics] = useState(null);
  const [refreshTick, setRefreshTick] = useState(0);
  const [loading, setLoading] = useState(true);

  const [showEdit, setShowEdit] = useState(false);
  const [showQr, setShowQr] = useState(false);
  const [showDelete, setShowDelete] = useState(false);
  const [deleting, setDeleting] = useState(false);

  const reloadDetails = useCallback(() => {
    setLoading(true);
    setRefreshTick((t) => t + 1);
  }, []);

  useEffect(() => {
    let cancelled = false;
    Promise.all([
      urlService.getUrl(id),
      urlService.getUrlAnalytics(id, range),
    ])
      .then(([urlData, analyticsData]) => {
        if (cancelled) return;
        setLink(urlData);
        setAnalytics(analyticsData);
      })
      .catch((error) => {
        if (!cancelled) {
          toast.error(extractErrorMessage(error, 'Failed to load link analytics.'));
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [id, range, refreshTick, toast]);

  const handleToggleStatus = async () => {
    if (!link) return;
    try {
      const updated = await urlService.updateStatus(link.id, !link.active);
      setLink(updated);
      toast.success(updated.active ? 'Link activated' : 'Link disabled');
    } catch (error) {
      toast.error(extractErrorMessage(error, 'Failed to toggle status.'));
    }
  };

  const handleDelete = async () => {
    if (!link) return;
    setDeleting(true);
    try {
      await urlService.deleteUrl(link.id);
      toast.success('Short link deleted');
      navigate('/links');
    } catch (error) {
      toast.error(extractErrorMessage(error, 'Failed to delete link.'));
    } finally {
      setDeleting(false);
    }
  };

  if (loading && !link) {
    return <LoadingSpinner label="Loading link details..." />;
  }

  if (!link) {
    return (
      <div className="card">
        <div className="card-body">
          <p>Link not found.</p>
          <Link to="/links" className="btn btn-secondary btn-sm">Back to My Links</Link>
        </div>
      </div>
    );
  }

  return (
    <div>
      <div style={{ marginBottom: 14 }}>
        <Link to="/links" style={{ display: 'inline-flex', alignItems: 'center', gap: 6, color: 'var(--text-secondary)', fontSize: 13.5 }}>
          <ArrowLeft size={15} /> Back to My Links
        </Link>
      </div>

      <div className="page-header">
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
            <h1 className="page-title">{link.title || `/${link.shortCode}`}</h1>
            <StatusBadge active={link.active} expired={link.expired} />
          </div>
          <div style={{ marginTop: 6, display: 'flex', alignItems: 'center', gap: 12, flexWrap: 'wrap' }}>
            <a href={link.shortUrl} target="_blank" rel="noopener noreferrer" className="mono-link">
              {link.shortUrl} <ExternalLink size={13} style={{ verticalAlign: 'middle' }} />
            </a>
            <span style={{ color: 'var(--text-muted)', fontSize: 13 }}>
              → {link.originalUrl}
            </span>
          </div>
          {link.description && (
            <p className="page-subtitle">{link.description}</p>
          )}
          <div style={{ marginTop: 6, fontSize: 12.5, color: 'var(--text-muted)' }}>
            Created {formatDateTime(link.createdAt)}
            {link.expiresAt ? ` · Expires ${formatDateTime(link.expiresAt)}` : ' · No expiration'}
          </div>
        </div>

        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <select
            className="form-select"
            style={{ width: 'auto' }}
            value={range}
            onChange={(e) => setRange(e.target.value)}
            aria-label="Date range"
          >
            <option value="7d">Last 7 days</option>
            <option value="30d">Last 30 days</option>
            <option value="90d">Last 90 days</option>
            <option value="all">All time</option>
          </select>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={() => copyToClipboard(link.shortUrl).then(() => toast.success('Copied!'))}
          >
            <Copy size={15} /> Copy
          </button>
          <button type="button" className="btn btn-secondary btn-sm" onClick={() => setShowQr(true)}>
            <QrCode size={15} /> QR
          </button>
          <button type="button" className="btn btn-secondary btn-sm" onClick={() => setShowEdit(true)}>
            <Edit3 size={15} /> Edit
          </button>
          <button type="button" className="btn btn-secondary btn-sm" onClick={handleToggleStatus}>
            <Power size={15} /> {link.active ? 'Disable' : 'Activate'}
          </button>
          <button type="button" className="btn btn-danger btn-sm" onClick={() => setShowDelete(true)}>
            <Trash2 size={15} /> Delete
          </button>
        </div>
      </div>

      <div className="kpi-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(210px, 1fr))' }}>
        <KpiCard label="Total Clicks" value={formatNumber(analytics?.totalClicks)} icon={<MousePointerClick size={20} />} accent="primary" />
        <KpiCard label="Clicks in Period" value={formatNumber(analytics?.rangeClicks)} icon={<TrendingUp size={20} />} accent="success" />
        <KpiCard
          label="Unique Visitors (Approx.)"
          value={formatNumber(analytics?.uniqueVisitors)}
          icon={<Users size={20} />}
          accent="neutral"
          hint="Based on salted IP hashes"
        />
        <KpiCard label="Clicks Today (UTC)" value={formatNumber(analytics?.clicksToday)} icon={<TrendingUp size={20} />} accent="warning" />
      </div>

      <div style={{ marginBottom: 24 }}>
        <ClicksOverTimeChart data={analytics?.clicksOverTime || []} title="Clicks Over Time" />
      </div>

      <div className="charts-two-col">
        <BreakdownChartCard title="Referrers" data={analytics?.referrers || []} />
        <BreakdownChartCard title="Browsers" data={analytics?.browsers || []} />
        <BreakdownChartCard title="Devices" data={analytics?.devices || []} />
        <BreakdownChartCard title="Operating Systems" data={analytics?.operatingSystems || []} />
      </div>

      {(analytics?.countries || []).length > 0 && (
        <BreakdownChartCard title="Geographic Distribution" data={analytics.countries} />
      )}

      {showEdit && (
        <EditLinkModal
          link={link}
          onClose={() => setShowEdit(false)}
          onSaved={() => reloadDetails()}
        />
      )}
      {showQr && <QrCodeModal link={link} onClose={() => setShowQr(false)} />}
      <ConfirmModal
        open={showDelete}
        title="Delete Short Link"
        message={`Delete /${link.shortCode}? Visitors will no longer be redirected, while analytics records remain safely preserved.`}
        confirmLabel="Delete Link"
        loading={deleting}
        onConfirm={handleDelete}
        onCancel={() => setShowDelete(false)}
      />
    </div>
  );
}
