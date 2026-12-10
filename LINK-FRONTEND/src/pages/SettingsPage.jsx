import { useState } from 'react';
import { Lock, Moon, Sun } from 'lucide-react';
import { authService } from '../services/authService';
import { useAuth } from '../hooks/useAuth';
import { useTheme } from '../hooks/useTheme';
import { useToast } from '../hooks/useToast';
import { extractErrorMessage, extractValidationErrors } from '../utils/formatters';

export function SettingsPage() {
  const { updateSessionToken } = useAuth();
  const { theme, setTheme } = useTheme();
  const toast = useToast();
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [fieldErrors, setFieldErrors] = useState({});

  const handleSubmit = async (event) => {
    event.preventDefault();
    const errors = {};
    if (!currentPassword) errors.currentPassword = 'Current password is required.';
    if (newPassword.length < 8) errors.newPassword = 'New password must be at least 8 characters.';
    if (newPassword !== confirmPassword) errors.confirmPassword = 'Passwords do not match.';

    setFieldErrors(errors);
    if (Object.keys(errors).length > 0) return;

    setSubmitting(true);
    try {
      const authData = await authService.changePassword({ currentPassword, newPassword });
      if (authData?.accessToken) {
        updateSessionToken(authData.accessToken, authData.user);
      }
      toast.success('Password updated. Other active sessions have been signed out.');
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
      setFieldErrors({});
    } catch (error) {
      const serverErrors = extractValidationErrors(error);
      if (Object.keys(serverErrors).length > 0) setFieldErrors(serverErrors);
      toast.error(extractErrorMessage(error, 'Failed to change password.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div style={{ maxWidth: 640 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Settings</h1>
          <p className="page-subtitle">Manage your appearance preference, password, and account security.</p>
        </div>
      </div>

      <div className="card" style={{ marginBottom: 20 }}>
        <div className="card-header">
          <h3 className="card-title" style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            {theme === 'dark' ? <Moon size={16} /> : <Sun size={16} />} Appearance
          </h3>
        </div>
        <div className="card-body" style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12 }}>
          <div>
            <div style={{ fontWeight: 600, fontSize: 14 }}>Color Theme</div>
            <div style={{ color: 'var(--text-secondary)', fontSize: 13 }}>
              Switch between light and dark interface modes.
            </div>
          </div>
          <div style={{ display: 'flex', gap: 8 }}>
            <button
              type="button"
              className={`btn btn-sm ${theme === 'light' ? 'btn-primary' : 'btn-secondary'}`}
              onClick={() => setTheme('light')}
            >
              <Sun size={15} /> Light
            </button>
            <button
              type="button"
              className={`btn btn-sm ${theme === 'dark' ? 'btn-primary' : 'btn-secondary'}`}
              onClick={() => setTheme('dark')}
            >
              <Moon size={15} /> Dark
            </button>
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h3 className="card-title" style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <Lock size={16} /> Change Password
          </h3>
        </div>
        <div className="card-body">
          <form onSubmit={handleSubmit} noValidate>
            <div className="form-group">
              <label htmlFor="currentPassword" className="form-label">Current password</label>
              <input
                id="currentPassword"
                type="password"
                className="form-input"
                autoComplete="current-password"
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
                required
              />
              {fieldErrors.currentPassword && <div className="form-error">{fieldErrors.currentPassword}</div>}
            </div>

            <div className="form-group">
              <label htmlFor="newPassword" className="form-label">New password</label>
              <input
                id="newPassword"
                type="password"
                className="form-input"
                autoComplete="new-password"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                required
              />
              {fieldErrors.newPassword && <div className="form-error">{fieldErrors.newPassword}</div>}
            </div>

            <div className="form-group">
              <label htmlFor="confirmNewPassword" className="form-label">Confirm new password</label>
              <input
                id="confirmNewPassword"
                type="password"
                className="form-input"
                autoComplete="new-password"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                required
              />
              {fieldErrors.confirmPassword && <div className="form-error">{fieldErrors.confirmPassword}</div>}
            </div>

            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting ? 'Updating...' : 'Update Password'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
