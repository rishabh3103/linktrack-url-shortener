export function TermsPage() {
  return (
    <div className="public-container" style={{ maxWidth: 780, paddingTop: 48, paddingBottom: 48 }}>
      <div className="card">
        <div className="card-body" style={{ padding: 32 }}>
          <h1 style={{ marginTop: 0, fontSize: 28 }}>Terms and Conditions</h1>
          <p style={{ color: 'var(--text-secondary)' }}>
            By creating an account or using LinkTrack, you agree to the following acceptable use rules.
          </p>
          <h3>1. Acceptable Destination URLs</h3>
          <p style={{ color: 'var(--text-secondary)' }}>
            Only valid HTTP and HTTPS destination URLs are permitted. Links used for phishing, malware distribution, or script injection schemes are strictly prohibited and blocked.
          </p>
          <h3>2. Link Lifecycle</h3>
          <p style={{ color: 'var(--text-secondary)' }}>
            Link owners are responsible for the destinations they configure, including expiration dates and active status toggles.
          </p>
          <h3>3. Service Availability & Rate Limits</h3>
          <p style={{ color: 'var(--text-secondary)' }}>
            Authentication and link-creation endpoints are rate-limited to protect platform stability.
          </p>
        </div>
      </div>
    </div>
  );
}
