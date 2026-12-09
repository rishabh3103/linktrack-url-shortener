import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Link2, Plus, Search } from 'lucide-react';
import { urlService } from '../services/urlService';
import { useToast } from '../hooks/useToast';
import { useDebounce } from '../hooks/useDebounce';
import { extractErrorMessage } from '../utils/formatters';
import { LoadingSpinner } from '../components/common/LoadingSpinner';
import { EmptyState } from '../components/common/EmptyState';
import { ConfirmModal } from '../components/common/ConfirmModal';
import { LinksTable } from '../components/links/LinksTable';
import { EditLinkModal } from '../components/links/EditLinkModal';
import { QrCodeModal } from '../components/links/QrCodeModal';

export function MyLinksPage() {
  const toast = useToast();
  const [searchInput, setSearchInput] = useState('');
  const debouncedSearch = useDebounce(searchInput, 300);
  const [status, setStatus] = useState('ALL');
  const [sortBy, setSortBy] = useState('createdAt');
  const [sortDir, setSortDir] = useState('desc');
  const [page, setPage] = useState(0);

  const [refreshTick, setRefreshTick] = useState(0);
  const [pageData, setPageData] = useState(null);
  const [loading, setLoading] = useState(true);

  const [editingLink, setEditingLink] = useState(null);
  const [qrLink, setQrLink] = useState(null);
  const [deletingLink, setDeletingLink] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const reloadLinks = useCallback(() => {
    setLoading(true);
    setRefreshTick((t) => t + 1);
  }, []);

  useEffect(() => {
    let cancelled = false;
    urlService
      .listUrls({
        search: debouncedSearch || undefined,
        status,
        sortBy,
        sortDir,
        page,
        size: 10,
      })
      .then((result) => {
        if (!cancelled) setPageData(result);
      })
      .catch((error) => {
        if (!cancelled) toast.error(extractErrorMessage(error, 'Failed to load links.'));
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [debouncedSearch, status, sortBy, sortDir, page, refreshTick, toast]);

  const handleToggleStatus = async (link) => {
    try {
      await urlService.updateStatus(link.id, !link.active);
      toast.success(link.active ? 'Link disabled' : 'Link activated');
      reloadLinks();
    } catch (error) {
      toast.error(extractErrorMessage(error, 'Failed to update status.'));
    }
  };

  const handleConfirmDelete = async () => {
    if (!deletingLink) return;
    setDeleting(true);
    try {
      await urlService.deleteUrl(deletingLink.id);
      toast.success('Short link deleted');
      setDeletingLink(null);
      reloadLinks();
    } catch (error) {
      toast.error(extractErrorMessage(error, 'Failed to delete link.'));
    } finally {
      setDeleting(false);
    }
  };

  const links = pageData?.content || [];

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">My Links</h1>
          <p className="page-subtitle">Search, filter, edit, generate QR codes, and manage link availability.</p>
        </div>
        <Link to="/links/new" className="btn btn-primary">
          <Plus size={16} />
          <span>New Short Link</span>
        </Link>
      </div>

      <div className="card" style={{ marginBottom: 20 }}>
        <div className="card-body" style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))',
          gap: 12,
          alignItems: 'center',
        }}>
          <div style={{ position: 'relative', gridColumn: 'span 2' }}>
            <Search
              size={16}
              style={{
                position: 'absolute',
                left: 12,
                top: '50%',
                transform: 'translateY(-50%)',
                color: 'var(--text-muted)',
              }}
            />
            <input
              type="search"
              className="form-input"
              style={{ paddingLeft: 36 }}
              placeholder="Search by destination, short code, alias, or title..."
              value={searchInput}
              onChange={(e) => {
                setSearchInput(e.target.value);
                setPage(0);
              }}
            />
          </div>

          <select
            className="form-select"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value);
              setPage(0);
            }}
            aria-label="Filter by status"
          >
            <option value="ALL">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
            <option value="EXPIRED">Expired</option>
          </select>

          <select
            className="form-select"
            value={`${sortBy}:${sortDir}`}
            onChange={(e) => {
              const [field, dir] = e.target.value.split(':');
              setSortBy(field);
              setSortDir(dir);
              setPage(0);
            }}
            aria-label="Sort links"
          >
            <option value="createdAt:desc">Newest first</option>
            <option value="createdAt:asc">Oldest first</option>
            <option value="totalClicks:desc">Most clicks</option>
            <option value="totalClicks:asc">Fewest clicks</option>
          </select>
        </div>
      </div>

      <div className="card">
        {loading ? (
          <LoadingSpinner label="Loading links..." />
        ) : links.length === 0 ? (
          <EmptyState
            icon={<Link2 size={22} />}
            title="No links found"
            description={
              debouncedSearch || status !== 'ALL'
                ? 'Try clearing your search or status filter.'
                : 'Create your first shortened link to get started.'
            }
            action={(
              <Link to="/links/new" className="btn btn-primary btn-sm">
                <Plus size={15} /> Create Short Link
              </Link>
            )}
          />
        ) : (
          <>
            <LinksTable
              links={links}
              onEdit={setEditingLink}
              onQr={setQrLink}
              onToggleStatus={handleToggleStatus}
              onDelete={setDeletingLink}
            />

            <div style={{
              padding: '14px 20px',
              borderTop: '1px solid var(--border-color)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              flexWrap: 'wrap',
              gap: 12,
              fontSize: 13.5,
              color: 'var(--text-secondary)',
            }}>
              <span>
                Page {(pageData?.page ?? 0) + 1} of {Math.max(1, pageData?.totalPages ?? 1)} ({pageData?.totalElements ?? 0} total)
              </span>
              <div style={{ display: 'flex', gap: 8 }}>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  disabled={pageData?.first}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                >
                  Previous
                </button>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  disabled={pageData?.last}
                  onClick={() => setPage((p) => p + 1)}
                >
                  Next
                </button>
              </div>
            </div>
          </>
        )}
      </div>

      <EditLinkModal
        link={editingLink}
        onClose={() => setEditingLink(null)}
        onSaved={() => reloadLinks()}
      />

      <QrCodeModal
        link={qrLink}
        onClose={() => setQrLink(null)}
      />

      <ConfirmModal
        open={Boolean(deletingLink)}
        title="Delete Short Link"
        message={`Are you sure you want to delete /${deletingLink?.shortCode}? Existing visitors will no longer be redirected, while historical analytics remain preserved.`}
        confirmLabel="Delete Link"
        loading={deleting}
        onConfirm={handleConfirmDelete}
        onCancel={() => setDeletingLink(null)}
      />
    </div>
  );
}
