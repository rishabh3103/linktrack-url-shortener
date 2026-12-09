import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Link2 } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { useToast } from '../hooks/useToast';
import { ThemeToggle } from '../components/common/ThemeToggle';
import { extractErrorMessage, extractValidationErrors } from '../utils/formatters';

export function LoginPage() {
  const { login } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const destination = location.state?.from?.pathname || '/dashboard';

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fieldsUnlocked, setFieldsUnlocked] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [fieldErrors, setFieldErrors] = useState({});
  const [formError, setFormError] = useState('');

  const handleSubmit = async (event) => {
    event.preventDefault();
    const errors = {};
    if (!email.trim()) errors.email = 'Email is required.';
    if (!password) errors.password = 'Password is required.';
    setFieldErrors(errors);
    setFormError('');
    if (Object.keys(errors).length > 0) return;

    setSubmitting(true);
    try {
      await login({ email: email.trim(), password });
      toast.success('Welcome back!');
      navigate(destination, { replace: true });
    } catch (error) {
      const serverErrors = extractValidationErrors(error);
      if (Object.keys(serverErrors).length > 0) setFieldErrors(serverErrors);
      const msg = extractErrorMessage(error, 'Invalid email or password.');
      setFormError(msg);
      toast.error(msg);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-card">
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 20 }}>
          <Link to="/" style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <div className="brand-mark">
              <Link2 size={18} />
            </div>
            <span style={{ fontWeight: 700, fontSize: 18 }}>LinkTrack</span>
          </Link>
          <ThemeToggle />
        </div>

        <h1 style={{ margin: '0 0 6px', fontSize: 22, fontWeight: 700 }}>Sign in to your account</h1>
        <p style={{ margin: '0 0 22px', color: 'var(--text-secondary)', fontSize: 14 }}>
          Manage your links and track click analytics.
        </p>

        {formError && (
          <div style={{
            padding: '10px 12px',
            borderRadius: 'var(--radius-md)',
            background: 'var(--danger-soft)',
            color: 'var(--danger)',
            fontSize: 13,
            marginBottom: 16,
          }}>
            {formError}
          </div>
        )}

        <form onSubmit={handleSubmit} autoComplete="off" noValidate>
          <div className="form-group">
            <label htmlFor="login-email" className="form-label">Email address</label>
            <input
              id="login-email"
              name="lt-login-email"
              type="email"
              className="form-input"
              placeholder="Enter your email"
              autoComplete="off"
              readOnly={!fieldsUnlocked}
              onFocus={() => setFieldsUnlocked(true)}
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
            />
            {fieldErrors.email && <div className="form-error">{fieldErrors.email}</div>}
          </div>

          <div className="form-group">
            <label htmlFor="login-password" className="form-label">Password</label>
            <input
              id="login-password"
              name="lt-login-password"
              type="password"
              className="form-input"
              placeholder="Enter your password"
              autoComplete="new-password"
              readOnly={!fieldsUnlocked}
              onFocus={() => setFieldsUnlocked(true)}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
            {fieldErrors.password && <div className="form-error">{fieldErrors.password}</div>}
          </div>

          <button type="submit" className="btn btn-primary" style={{ width: '100%' }} disabled={submitting}>
            {submitting ? 'Signing in...' : 'Sign in'}
          </button>
        </form>

        <p style={{ margin: '18px 0 0', textAlign: 'center', fontSize: 13.5, color: 'var(--text-secondary)' }}>
          Don&apos;t have an account?{' '}
          <Link to="/register" style={{ color: 'var(--primary)', fontWeight: 600 }}>Create one</Link>
        </p>
      </div>
    </div>
  );
}
