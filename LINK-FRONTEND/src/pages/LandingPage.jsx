import { Link } from 'react-router-dom';
import { ArrowRight, BarChart3, Clock, Link2, QrCode, ShieldCheck } from 'lucide-react';

const FEATURES = [
  {
    icon: Link2,
    title: 'Custom Aliases & Smart Codes',
    description: 'Generate collision-safe Base62 short links or brandable custom aliases with instant copy and link controls.',
  },
  {
    icon: BarChart3,
    title: 'Real-Time Click Analytics',
    description: 'Track clicks over time, referrers, browsers, operating systems, devices, and approximate unique visitors.',
  },
  {
    icon: QrCode,
    title: 'Instant QR Code Downloads',
    description: 'Preview and export high-contrast PNG QR codes for any short link or custom alias in one click.',
  },
  {
    icon: Clock,
    title: 'Automated Link Expiration',
    description: 'Schedule expiration timestamps for time-bound campaigns while keeping historical analytics intact.',
  },
  {
    icon: ShieldCheck,
    title: 'Security & Privacy First',
    description: 'Safe scheme validation, salted IP hashing without raw IP exposure, and JWT-protected link management.',
  },
];

export function LandingPage() {
  return (
    <div>
      <section style={{ padding: '72px 0 56px', borderBottom: '1px solid var(--border-color)', background: 'var(--bg-surface)' }}>
        <div className="public-container" style={{ maxWidth: 820, textAlign: 'center' }}>
          <span className="badge badge-neutral" style={{ marginBottom: 18 }}>
            URL Shortener & Click Analytics Platform
          </span>
          <h1 style={{
            margin: '0 0 18px',
            fontSize: 'clamp(32px, 5vw, 48px)',
            lineHeight: 1.15,
            fontWeight: 800,
            letterSpacing: '-0.03em',
          }}>
            Shorten links, share QR codes, and measure every click cleanly.
          </h1>
          <p style={{
            margin: '0 auto 30px',
            maxWidth: 620,
            fontSize: 17,
            color: 'var(--text-secondary)',
          }}>
            LinkTrack gives developers, marketers, and teams a reliable workspace to manage branded short URLs, monitor traffic sources, and control link lifecycles.
          </p>
          <div style={{ display: 'flex', justifyContent: 'center', gap: 12, flexWrap: 'wrap' }}>
            <Link to="/register" className="btn btn-primary">
              <span>Create free account</span>
              <ArrowRight size={16} />
            </Link>
            <Link to="/login" className="btn btn-secondary">
              Sign in to dashboard
            </Link>
          </div>
        </div>
      </section>

      <section style={{ padding: '56px 0' }}>
        <div className="public-container">
          <div style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))',
            gap: 20,
          }}>
            {FEATURES.map(({ icon, title, description }) => {
              const Icon = icon;
              return (
                <div key={title} className="card">
                  <div className="card-body">
                    <div style={{
                      width: 40,
                      height: 40,
                      borderRadius: 'var(--radius-md)',
                      background: 'var(--primary-soft)',
                      color: 'var(--primary)',
                      display: 'grid',
                      placeItems: 'center',
                      marginBottom: 14,
                    }}>
                      <Icon size={20} />
                    </div>
                    <h3 style={{ margin: '0 0 8px', fontSize: 16, fontWeight: 600 }}>{title}</h3>
                    <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: 14 }}>{description}</p>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </section>
    </div>
  );
}
