export function StatusBadge({ value }: { value: string }) {
  const map: Record<string, string> = {
    ACTIVE: 'badge-success',
    PRESENT: 'badge-success',
    GRADED: 'badge-success',
    ADMIN: 'badge-primary',
    TRAINER: 'badge-info',
    STUDENT: 'badge-primary',
    ASSIGNMENT: 'badge-info',
    PROJECT: 'badge-primary',
    EXAM: 'badge-warning',
    UPCOMING: 'badge-info',
    SUBMITTED: 'badge-info',
    LATE: 'badge-warning',
    EXCUSED: 'badge-info',
    COMPLETED: 'badge-muted',
    DROPPED: 'badge-danger',
    ABSENT: 'badge-danger',
    INACTIVE: 'badge-danger',
    PENDING: 'badge-warning',
  };
  const cls = map[value] ?? 'badge-muted';
  return <span className={`badge ${cls}`}>{value}</span>;
}
