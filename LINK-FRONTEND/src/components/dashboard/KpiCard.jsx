export function KpiCard({ label, value, icon, accent = 'primary', hint }) {
  const colors = {
    primary: { bg: 'var(--primary-soft)', fg: 'var(--primary)' },
    success: { bg: 'var(--success-soft)', fg: 'var(--success)' },
    warning: { bg: 'var(--warning-soft)', fg: 'var(--warning)' },
    neutral: { bg: 'var(--bg-subtle)', fg: 'var(--text-secondary)' },
  };
  const palette = colors[accent] || colors.primary;

  return (
    <div className="card">
      <div className="card-body" style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: 12 }}>
        <div>
          <div style={{ fontSize: 13, fontWeight: 500, color: 'var(--text-secondary)' }}>{label}</div>
          <div style={{ fontSize: 28, fontWeight: 700, letterSpacing: '-0.02em', marginTop: 6 }}>
            {value}
          </div>
          {hint && (
            <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 4 }}>{hint}</div>
          )}
        </div>
        {icon && (
          <div style={{
            width: 40,
            height: 40,
            borderRadius: 'var(--radius-md)',
            background: palette.bg,
            color: palette.fg,
            display: 'grid',
            placeItems: 'center',
            flexShrink: 0,
          }}>
            {icon}
          </div>
        )}
      </div>
    </div>
  );
}
