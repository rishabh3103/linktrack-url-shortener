export function EmptyState({ icon, title, description, action }) {
  return (
    <div style={{
      textAlign: 'center',
      padding: '48px 24px',
      display: 'flex',
      flexDirection: 'column',
      alignItems: 'center',
      gap: 10,
    }}>
      {icon && (
        <div style={{
          width: 48,
          height: 48,
          borderRadius: 'var(--radius-md)',
          background: 'var(--bg-subtle)',
          color: 'var(--text-muted)',
          display: 'grid',
          placeItems: 'center',
          marginBottom: 4,
        }}>
          {icon}
        </div>
      )}
      <h3 style={{ margin: 0, fontSize: 16, fontWeight: 600 }}>{title}</h3>
      {description && (
        <p style={{ margin: 0, maxWidth: 380, color: 'var(--text-secondary)', fontSize: 14 }}>
          {description}
        </p>
      )}
      {action && <div style={{ marginTop: 8 }}>{action}</div>}
    </div>
  );
}
