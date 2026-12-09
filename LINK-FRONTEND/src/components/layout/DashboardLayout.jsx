import { useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  BarChart3,
  ChevronDown,
  LayoutDashboard,
  Link2,
  LogOut,
  Menu,
  Plus,
  Settings,
  User,
  X,
} from 'lucide-react';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import { ThemeToggle } from '../common/ThemeToggle';

const NAV_ITEMS = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/links', label: 'My Links', icon: Link2 },
  { to: '/links/new', label: 'Create Link', icon: Plus },
  { to: '/analytics', label: 'Analytics', icon: BarChart3 },
  { to: '/profile', label: 'Profile', icon: User },
  { to: '/settings', label: 'Settings', icon: Settings },
];

export function DashboardLayout() {
  const { user, logout } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);

  const handleLogout = async () => {
    await logout();
    toast.info('Signed out successfully');
    navigate('/login');
  };

  return (
    <div className="app-shell">
      <div
        className={`sidebar-overlay ${sidebarOpen ? 'open' : ''}`}
        onClick={() => setSidebarOpen(false)}
      />

      <aside className={`sidebar ${sidebarOpen ? 'open' : ''}`}>
        <div className="sidebar-brand">
          <div className="brand-mark">
            <Link2 size={18} />
          </div>
          <span>LinkTrack</span>
          <button
            type="button"
            className="mobile-menu-btn"
            style={{ marginLeft: 'auto' }}
            onClick={() => setSidebarOpen(false)}
            aria-label="Close sidebar"
          >
            <X size={16} />
          </button>
        </div>

        <nav className="sidebar-nav" aria-label="Main navigation">
          {NAV_ITEMS.map(({ to, label, icon }) => {
            const Icon = icon;
            return (
              <NavLink
                key={to}
                to={to}
                end={to === '/links'}
                className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                onClick={() => setSidebarOpen(false)}
              >
                <Icon size={18} />
                <span>{label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="sidebar-footer">
          <button
            type="button"
            className="btn btn-ghost"
            style={{ width: '100%', justifyContent: 'flex-start', color: 'var(--danger)' }}
            onClick={handleLogout}
          >
            <LogOut size={17} />
            <span>Sign out</span>
          </button>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div className="topbar-left">
            <button
              type="button"
              className="mobile-menu-btn"
              onClick={() => setSidebarOpen(true)}
              aria-label="Open menu"
            >
              <Menu size={18} />
            </button>
            <Link to="/links/new" className="btn btn-primary btn-sm">
              <Plus size={16} />
              <span>Shorten URL</span>
            </Link>
          </div>

          <div className="topbar-actions" style={{ position: 'relative' }}>
            <ThemeToggle />
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => setMenuOpen((prev) => !prev)}
            >
              <span style={{
                width: 24,
                height: 24,
                borderRadius: '50%',
                background: 'var(--primary-soft)',
                color: 'var(--primary)',
                display: 'grid',
                placeItems: 'center',
                fontWeight: 700,
                fontSize: 12,
              }}>
                {(user?.name || 'U').charAt(0).toUpperCase()}
              </span>
              <span>{user?.name || 'Account'}</span>
              <ChevronDown size={15} />
            </button>

            {menuOpen && (
              <div
                className="card"
                style={{
                  position: 'absolute',
                  top: 'calc(100% + 8px)',
                  right: 0,
                  minWidth: 210,
                  boxShadow: 'var(--shadow-md)',
                  zIndex: 50,
                  padding: 8,
                }}
                onMouseLeave={() => setMenuOpen(false)}
              >
                <div style={{ padding: '8px 10px', borderBottom: '1px solid var(--border-color)', marginBottom: 6 }}>
                  <div style={{ fontWeight: 600, fontSize: 13.5 }}>{user?.name}</div>
                  <div style={{ color: 'var(--text-muted)', fontSize: 12 }}>{user?.email}</div>
                </div>
                <Link
                  to="/profile"
                  className="nav-item"
                  onClick={() => setMenuOpen(false)}
                >
                  <User size={15} /> Profile
                </Link>
                <Link
                  to="/settings"
                  className="nav-item"
                  onClick={() => setMenuOpen(false)}
                >
                  <Settings size={15} /> Settings
                </Link>
                <button
                  type="button"
                  className="nav-item"
                  style={{ width: '100%', border: 'none', background: 'transparent', color: 'var(--danger)' }}
                  onClick={handleLogout}
                >
                  <LogOut size={15} /> Sign out
                </button>
              </div>
            )}
          </div>
        </header>

        <main className="page-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
