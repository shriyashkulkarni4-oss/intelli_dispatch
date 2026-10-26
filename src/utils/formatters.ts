import { NotificationStatus } from '../types/notification';

export function formatDate(isoString: string): string {
  try {
    const d = new Date(isoString);
    return d.toLocaleString('en-US', {
      month: 'short',
      day: 'numeric',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
      hour12: true
    });
  } catch {
    return isoString;
  }
}

export function formatTimeOnly(isoString: string): string {
  try {
    const d = new Date(isoString);
    return d.toLocaleTimeString('en-US', {
      hour: '2-digit',
      minute: '2-digit',
      hour12: true
    });
  } catch {
    return isoString;
  }
}

export function formatRelativeTime(isoString: string): string {
  try {
    const now = new Date().getTime();
    const then = new Date(isoString).getTime();
    const diffSec = Math.floor((now - then) / 1000);

    if (diffSec < 60) return `${Math.max(1, diffSec)}s ago`;
    const diffMin = Math.floor(diffSec / 60);
    if (diffMin < 60) return `${diffMin}m ago`;
    const diffHr = Math.floor(diffMin / 60);
    if (diffHr < 24) return `${diffHr}h ago`;
    const diffDays = Math.floor(diffHr / 24);
    return `${diffDays}d ago`;
  } catch {
    return 'recently';
  }
}

export function getStatusDisplayName(status: NotificationStatus): string {
  switch (status) {
    case 'processed':
      return 'Processed';
    case 'pending':
      return 'Pending';
    case 'processing':
      return 'Processing';
    case 'failed':
      return 'Failed';
    default:
      return status;
  }
}

export function getStatusBadgeClasses(status: NotificationStatus): { text: string; bg: string; dot: string } {
  switch (status) {
    case 'processed':
      return {
        text: 'text-status-success-text',
        bg: 'bg-status-success-bg',
        dot: 'bg-emerald-600 dark:bg-emerald-400'
      };
    case 'pending':
      return {
        text: 'text-status-pending-text',
        bg: 'bg-status-pending-bg',
        dot: 'bg-amber-600 dark:bg-amber-400'
      };
    case 'processing':
      return {
        text: 'text-status-processing-text',
        bg: 'bg-status-processing-bg',
        dot: 'bg-blue-600 dark:bg-blue-400 animate-pulse'
      };
    case 'failed':
      return {
        text: 'text-status-failed-text',
        bg: 'bg-status-failed-bg',
        dot: 'bg-rose-600 dark:bg-rose-400'
      };
    default:
      return {
        text: 'text-status-neutral-text',
        bg: 'bg-status-neutral-bg',
        dot: 'bg-stone-500'
      };
  }
}
