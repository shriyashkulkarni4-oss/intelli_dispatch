import { NotificationItem, NotificationStatus } from '../types/notification';
import { INITIAL_DEMO_NOTIFICATIONS } from '../data/demoNotifications';
import { calculateSimulatedPriorityScore } from '../utils/priorityScore';

const STORAGE_KEY = 'intellidispatch_notifications_v1';

export class MockNotificationService {
  public static getNotifications(): NotificationItem[] {
    try {
      const stored = localStorage.getItem(STORAGE_KEY);
      if (stored) {
        const parsed = JSON.parse(stored);
        if (Array.isArray(parsed) && parsed.length > 0) {
          return parsed;
        }
      }
    } catch (e) {
      console.warn('Could not read from localStorage, using in-memory demo data:', e);
    }
    // Fallback to initial demo notifications
    return [...INITIAL_DEMO_NOTIFICATIONS];
  }

  public static saveNotifications(items: NotificationItem[]): void {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(items));
    } catch (e) {
      console.warn('Could not persist to localStorage:', e);
    }
  }

  public static addNotification(
    data: {
      source: NotificationItem['source'];
      sender: string;
      message: string;
      category: NotificationItem['category'];
      urgency: number;
      baseImportance: number;
      deadlineHours: number;
    }
  ): NotificationItem {
    const current = this.getNotifications();
    const nextNum = 1000 + current.length + 1;
    const simulatedScore = calculateSimulatedPriorityScore(
      data.urgency,
      data.baseImportance,
      data.deadlineHours
    );

    const newItem: NotificationItem = {
      id: `NTF-${nextNum}`,
      source: data.source,
      sender: data.sender.trim(),
      message: data.message.trim(),
      category: data.category,
      urgency: Number(data.urgency),
      baseImportance: Number(data.baseImportance),
      deadlineHours: Number(data.deadlineHours),
      priorityScore: simulatedScore,
      status: 'pending',
      createdAt: new Date().toISOString()
    };

    const updated = [newItem, ...current];
    this.saveNotifications(updated);
    return newItem;
  }

  public static deleteNotification(id: string): NotificationItem[] {
    const current = this.getNotifications();
    const updated = current.filter(item => item.id !== id);
    this.saveNotifications(updated);
    return updated;
  }

  public static updateStatus(id: string, newStatus: NotificationStatus): NotificationItem[] {
    const current = this.getNotifications();
    const updated = current.map(item => {
      if (item.id === id) {
        return {
          ...item,
          status: newStatus,
          processedAt: newStatus === 'processed' ? new Date().toISOString() : item.processedAt
        };
      }
      return item;
    });
    this.saveNotifications(updated);
    return updated;
  }

  public static resetToDefault(): NotificationItem[] {
    try {
      localStorage.removeItem(STORAGE_KEY);
    } catch (e) {
      console.warn('Failed to clear localStorage:', e);
    }
    const fresh = [...INITIAL_DEMO_NOTIFICATIONS];
    this.saveNotifications(fresh);
    return fresh;
  }
}
