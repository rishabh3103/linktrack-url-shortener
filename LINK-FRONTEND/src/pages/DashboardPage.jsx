import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Activity, Link2, MousePointerClick, Plus, TrendingUp, Users } from 'lucide-react';
import { dashboardService } from '../services/dashboardService';
import { useToast } from '../hooks/useToast';
import { extractErrorMessage, formatNumber } from '../utils/formatters';
import { LoadingSpinner } from '../components/common/LoadingSpinner';
import { KpiCard } from '../components/dashboard/KpiCard';
import { TopLinksCard } from '../components/dashboard/TopLinksCard';
import { ClicksOverTimeChart } from '../components/analytics/ClicksOverTimeChart';
import { BreakdownChartCard } from '../components/analytics/BreakdownChartCard';
import { CreateLinkForm } from '../components/links/CreateLinkForm';

export function DashboardPage() {
  const toast = useToast();
  const [range, setRange] = useState('7d');
  const [summary, setSummary] = useState(null);
  const [clicks, setClicks] = useState([]);
  const [topLinks, setTopLinks] = useState([]);
  const [referrers, setReferrers] = useState([]);
  const [devices, setDevices] = useState([]);
  const [refreshTick, setRefreshTick] = useState(0);
  const [loading, setLoading] = useState(true);
  const [showQuickCreate, setShowQuickCreate] = useState(false);

  const reloadDashboard = useCallback(() => {
    setLoading(true);
    setRefreshTick((t) => t + 1);
  }, []);

  useEffect(() => {
    let cancelled = false;
    Promise.all([
      dashboardService.getSummary(),
      dashboardService.getClicks(range, 'daily'),
      dashboardService.getTopLinks(5),
      dashboardService.getReferrers(range),
      dashboardService.getDevices(range),
    ])
      .then(([summaryRes, clicksRes, topRes, refRes, devRes]) => {
        if (cancelled) return;
        setSummary(summaryRes);
        setClicks(clicksRes);
        setTopLinks(topRes);
        setReferrers(refRes);
        setDevices(devRes);
      })
      .catch((error) => {
        if (!cancelled) {
          toast.error(extractErrorMessage(error, 'Failed to load dashboard data.'));
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [range, refreshTick, toast]);

  if (loading && !summary) {
    return <LoadingSpinner label="Loading dashboard..." />;
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Dashboard</h1>
          <p className="page-subtitle">Overview of your shortened URLs and recent traffic.</p>
        </div>
        <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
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
            className="btn btn-primary"
            onClick={() => setShowQuickCreate((prev) => !prev)}
          >
            <Plus size={16} />
            <span>Quick Create</span>
          </button>
        </div>
      </div>

      {showQuickCreate && (
        <div className="card" style={{ marginBottom: 24 }}>
          <div className="card-header">
            <h3 className="card-title">Quick Create Short Link</h3>
            <button type="button" className="btn btn-ghost btn-sm" onClick={() => setShowQuickCreate(false)}>
              Close
            </button>
          </div>
          <div className="card-body">
            <CreateLinkForm
              onCreated={() => {
                setShowQuickCreate(false);
                reloadDashboard();
              }}
            />
          </div>
        </div>
      )}

      <div className="kpi-grid">
        <KpiCard
          label="Total Links"
          value={formatNumber(summary?.totalLinks)}
          icon={<Link2 size={20} />}
          accent="primary"
        />
        <KpiCard
          label="Active Links"
          value={formatNumber(summary?.activeLinks)}
          icon={<Activity size={20} />}
          accent="success"
        />
        <KpiCard
          label="Total Clicks"
          value={formatNumber(summary?.totalClicks)}
          icon={<MousePointerClick size={20} />}
          accent="primary"
          hint={`${formatNumber(summary?.uniqueVisitors)} approx. unique visitors`}
        />
        <KpiCard
          label="Clicks Today (UTC)"
          value={formatNumber(summary?.clicksToday)}
          icon={<TrendingUp size={20} />}
          accent="warning"
        />
      </div>

      <div className="charts-grid">
        <ClicksOverTimeChart data={clicks} title="Clicks Over Time" />
        <BreakdownChartCard
          title="Top Referrers"
          data={referrers}
          emptyMessage="No referrer traffic recorded in this period."
        />
      </div>

      <div className="charts-grid">
        <TopLinksCard links={topLinks} />
        <BreakdownChartCard
          title="Device Distribution"
          data={devices}
          emptyMessage="No device traffic recorded yet."
        />
      </div>

      <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 12 }}>
        <Link to="/analytics" className="btn btn-secondary btn-sm">
          <Users size={15} />
          <span>Open Full Analytics</span>
        </Link>
      </div>
    </div>
  );
}
