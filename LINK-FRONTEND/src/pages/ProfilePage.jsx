import { Link } from 'react-router-dom';
import { Calendar, Mail, Shield, User } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { formatDateTime } from '../utils/formatters';

export function ProfilePage() {
  const { user } = useAuth();

  return (
    <div style={{ maxWidth: 680 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Profile</h1>
          <p className="page-subtitle">Your authenticated account details.</p>
        </div>
        <Link to="/settings" className="btn btn-secondary btn-sm">
          Security Settings
        </Link>
      </div>

      <div className="card">
        <div className="card-body">
          <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 24 }}>
            <div style={{
              width: 56,
              height: 56,
              borderRadius: '50%',
              background: 'var(--primary-soft)',
              color: 'var(--primary)',
              display: 'grid',
              placeItems: 'center',
              fontSize: 22,
              fontWeight: 700,
            }}>
              {(user?.name || 'U').charAt(0).toUpperCase()}
            </div>
            <div>
              <div style={{ fontSize: 18, fontWeight: 700 }}>{user?.name}</div>
              <div style={{ fontSize: 13.5, color: 'var(--text-secondary)' }}>{user?.email}</div>
            </div>
          </div>

          <div style={{ display: 'grid', gap: 14 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, fontSize: 14 }}>
              <User size={16} color="var(--text-muted)" />
              <span style={{ color: 'var(--text-secondary)', width: 120 }}>Full name</span>
              <strong>{user?.name}</strong>
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, fontSize: 14 }}>
              <Mail size={16} color="var(--text-muted)" />
              <span style={{ color: 'var(--text-secondary)', width: 120 }}>Email</span>
              <strong>{user?.email}</strong>
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, fontSize: 14 }}>
              <Shield size={16} color="var(--text-muted)" />
              <span style={{ color: 'var(--text-secondary)', width: 120 }}>Role</span>
              <span className="badge badge-neutral">{user?.role}</span>
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, fontSize: 14 }}>
              <Calendar size={16} color="var(--text-muted)" />
              <span style={{ color: 'var(--text-secondary)', width: 120 }}>Member since</span>
              <strong>{formatDateTime(user?.createdAt)}</strong>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
