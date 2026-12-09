export function StatusBadge({ active, expired }) {
  if (expired) {
    return <span className="badge badge-warning">Expired</span>;
  }
  if (active) {
    return <span className="badge badge-success">Active</span>;
  }
  return <span className="badge badge-neutral">Inactive</span>;
}
