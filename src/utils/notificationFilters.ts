import {
  NotificationItem,
  NotificationFilterOptions,
  NotificationSortOptions
} from '../types/notification';
import { getPriorityTier } from './priorityScore';

export function filterNotifications(
  items: NotificationItem[],
  filters: NotificationFilterOptions
): NotificationItem[] {
  return items.filter(item => {
    // Search query matching ID, sender, or message
    if (filters.searchQuery.trim()) {
      const q = filters.searchQuery.toLowerCase().trim();
      const matchId = item.id.toLowerCase().includes(q);
      const matchSender = item.sender.toLowerCase().includes(q);
      const matchMsg = item.message.toLowerCase().includes(q);
      if (!matchId && !matchSender && !matchMsg) {
        return false;
      }
    }

    // Source filter
    if (filters.source && filters.source !== 'all') {
      if (item.source.toLowerCase() !== filters.source.toLowerCase()) {
        return false;
      }
    }

    // Category filter
    if (filters.category && filters.category !== 'all') {
      if (item.category.toLowerCase() !== filters.category.toLowerCase()) {
        return false;
      }
    }

    // Status filter
    if (filters.status && filters.status !== 'all') {
      if (item.status.toLowerCase() !== filters.status.toLowerCase()) {
        return false;
      }
    }

    // Priority tier filter
    if (filters.priorityTier && filters.priorityTier !== 'all') {
      const tier = getPriorityTier(item.priorityScore);
      if (tier !== filters.priorityTier.toLowerCase()) {
        return false;
      }
    }

    return true;
  });
}

export function sortNotifications(
  items: NotificationItem[],
  sort: NotificationSortOptions
): NotificationItem[] {
  return [...items].sort((a, b) => {
    let comparison = 0;

    switch (sort.field) {
      case 'createdAt':
        comparison = new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime();
        break;
      case 'priorityScore':
        comparison = a.priorityScore - b.priorityScore;
        break;
      case 'urgency':
        comparison = a.urgency - b.urgency;
        break;
      case 'deadlineHours':
        comparison = a.deadlineHours - b.deadlineHours;
        break;
      case 'source':
        comparison = a.source.localeCompare(b.source);
        break;
      case 'status':
        comparison = a.status.localeCompare(b.status);
        break;
      default:
        comparison = 0;
    }

    return sort.direction === 'asc' ? comparison : -comparison;
  });
}
