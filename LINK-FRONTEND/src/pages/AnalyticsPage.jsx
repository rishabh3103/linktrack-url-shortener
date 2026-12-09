import { useEffect, useState } from 'react';
import { Globe, MousePointerClick, TrendingUp, Users } from 'lucide-react';
import { dashboardService } from '../services/dashboardService';
import { useToast } from '../hooks/useToast';
import { extractErrorMessage, formatNumber } from '../utils/formatters';
import { LoadingSpinner } from '../components/common/LoadingSpinner';
import { KpiCard } from '../components/dashboard/KpiCard';
import { TopLinksCard } from '../components/dashboard/TopLinksCard';
import { ClicksOverTimeChart } from '../components/analytics/ClicksOverTimeChart';
import { BreakdownChartCard } from '../components/analytics/BreakdownChartCard';

export function AnalyticsPage() {
  const toast = useToast();
  const [range, setRange] = useState('30d');
  const [granularity, setGranularity] = useState('daily');
  const [summary, setSummary] = useState(null);
  const [clicks, setClicks] = useState([]);
  const [topLinks, setTopLinks] = useState([]);
  const [referrers, setReferrers] = useState([]);
  const [browsers, setBrowsers] = useState([]);
  const [devices, setDevices] = useState([]);
  const [countries, setCountries] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let cancelled = false;
    Promise.all([
      dashboardService.getSummary(),
      dashboardService.getClicks(range, granularity),
      dashboardService.getTopLinks(10),
      dashboardService.getReferrers(range),
      dashboardService.getBrowsers(range),
      dashboardService.getDevices(range),
      dashboardService.getCountries(range),
    ])
      .then(([s, c, t, r, b, d, geo]) => {
        if (cancelled) return;
        setSummary(s);
        setClicks(c);
        setTopLinks(t);
        setReferrers(r);
        setBrowsers(b);
        setDevices(d);
        setCountries(geo);
      })
      .catch((error) => {
        if (!cancelled) {
          toast.error(extractErrorMessage(error, 'Failed to load analytics.'));
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [range, granularity, toast]);

  if (loading && !summary) {
    return <LoadingSpinner label="Loading analytics..." />;
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Analytics</h1>
          <p className="page-subtitle">Aggregated performance across all your shortened links.</p>
        </div>

        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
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

          <select
            className="form-select"
            style={{ width: 'auto' }}
            value={granularity}
            onChange={(e) => setGranularity(e.target.value)}
            aria-label="Granularity"
          >
            <option value="daily">Daily</option>
            <option value="monthly">Monthly</option>
          </select>
        </div>
      </div>

      <div className="kpi-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(210px, 1fr))' }}>
        <KpiCard label="Total Clicks" value={formatNumber(summary?.totalClicks)} icon={<MousePointerClick size={20} />} accent="primary" />
        <KpiCard
          label="Unique Visitors (Approx.)"
          value={formatNumber(summary?.uniqueVisitors)}
          icon={<Users size={20} />}
          accent="success"
          hint="Computed from anonymized IP hashes"
        />
        <KpiCard label="Clicks Today (UTC)" value={formatNumber(summary?.clicksToday)} icon={<TrendingUp size={20} />} accent="warning" />
        <KpiCard label="Tracked Countries" value={formatNumber(countries.length)} icon={<Globe size={20} />} accent="neutral" />
      </div>

      <div style={{ marginBottom: 24 }}>
        <ClicksOverTimeChart
          data={clicks}
          title={granularity === 'monthly' ? 'Monthly Click Activity' : 'Daily Click Activity'}
        />
      </div>

      <div className="charts-two-col">
        <BreakdownChartCard title="Referrer Sources" data={referrers} />
        <BreakdownChartCard title="Browser Distribution" data={browsers} />
        <BreakdownChartCard title="Device Distribution" data={devices} />
        <BreakdownChartCard
          title="Geographic Distribution"
          data={countries}
          emptyMessage="Geographic breakdown appears when proxy geolocation headers are present."
        />
      </div>

      <TopLinksCard links={topLinks} />
    </div>
  );
}
