export function PrivacyPage() {
  return (
    <div className="public-container" style={{ maxWidth: 780, paddingTop: 48, paddingBottom: 48 }}>
      <div className="card">
        <div className="card-body" style={{ padding: 32 }}>
          <h1 style={{ marginTop: 0, fontSize: 28 }}>Privacy Policy</h1>
          <p style={{ color: 'var(--text-secondary)' }}>
            LinkTrack is committed to privacy-conscious URL shortening and analytics.
          </p>
          <h3>1. Account Data</h3>
          <p style={{ color: 'var(--text-secondary)' }}>
            When you register, we store your name, email address, and a BCrypt-hashed representation of your password. Plain-text passwords are never stored or returned.
          </p>
          <h3>2. Click Analytics & IP Anonymization</h3>
          <p style={{ color: 'var(--text-secondary)' }}>
            When a visitor opens a shortened link, LinkTrack records the click timestamp, referrer domain, browser family, operating system, and device category. Visitor IP addresses are converted into a salted SHA-256 hash solely to approximate unique visitors and are never exposed in raw form.
          </p>
          <h3>3. Data Retention & Deletion</h3>
          <p style={{ color: 'var(--text-secondary)' }}>
            You may disable or delete your shortened links at any time from your dashboard. Deleted links stop redirecting immediately.
          </p>
        </div>
      </div>
    </div>
  );
}
