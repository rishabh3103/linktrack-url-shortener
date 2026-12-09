export function LoadingSpinner({ label = 'Loading...' }) {
  return (
    <div style={{
      display: 'flex',
      flexDirection: 'column',
      alignItems: 'center',
      justifyContent: 'center',
      gap: 12,
      padding: '48px 16px',
      color: 'var(--text-secondary)',
      fontSize: 14,
    }}>
      <div className="spinner" aria-hidden="true" />
      <span>{label}</span>
    </div>
  );
}
