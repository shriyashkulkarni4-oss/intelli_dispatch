import React, { createContext, useContext, useState, useMemo } from 'react';
import {
  NotificationItem,
  NotificationStatus,
  QueueActivityLog
} from '../types/notification';
import { MockNotificationService } from '../services/mockNotificationService';

interface NotificationStats {
  total: number;
  pending: number;
  processing: number;
  processed: number;
  failed: number;
  avgPriority: number;
  simulatedThroughput: string;
}

interface NotificationContextType {
  notifications: NotificationItem[];
  stats: NotificationStats;
  activityLogs: QueueActivityLog[];
  tablePageSize: number;
  setTablePageSize: (size: number) => void;
  addNotification: (data: {
    source: NotificationItem['source'];
    sender: string;
    message: string;
    category: NotificationItem['category'];
    urgency: number;
    baseImportance: number;
    deadlineHours: number;
  }) => NotificationItem;
  deleteNotification: (id: string) => void;
  updateStatus: (id: string, status: NotificationStatus) => void;
  resetDemoData: () => void;
  getNotificationById: (id: string) => NotificationItem | undefined;
}

const NotificationContext = createContext<NotificationContextType | undefined>(undefined);

const INITIAL_LOGS: QueueActivityLog[] = [
  {
    id: 'log-1',
    timestamp: new Date(Date.now() - 4 * 60 * 1000).toISOString(),
    type: 'status_change',
    message: 'Dispatched NTF-1001 to worker thread 02 [Simulated]',
    notificationId: 'NTF-1001'
  },
  {
    id: 'log-2',
    timestamp: new Date(Date.now() - 15 * 60 * 1000).toISOString(),
    type: 'added',
    message: 'Enqueued high-priority NTF-1010 into inspection buffer [Simulated]',
    notificationId: 'NTF-1010'
  },
  {
    id: 'log-3',
    timestamp: new Date(Date.now() - 35 * 60 * 1000).toISOString(),
    type: 'refresh',
    message: 'Queue health verified. Memory pool stable at 41MB [Simulated]'
  }
];

export const NotificationProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [notifications, setNotifications] = useState<NotificationItem[]>(() => {
    return MockNotificationService.getNotifications();
  });

  const [activityLogs, setActivityLogs] = useState<QueueActivityLog[]>(INITIAL_LOGS);

  const [tablePageSize, setTablePageSizeState] = useState<number>(() => {
    try {
      const stored = localStorage.getItem('intellidispatch_page_size');
      if (stored) return parseInt(stored, 10) || 10;
    } catch {
      // ignore
    }
    return 10;
  });

  const setTablePageSize = (size: number) => {
    setTablePageSizeState(size);
    try {
      localStorage.setItem('intellidispatch_page_size', String(size));
    } catch {
      // ignore
    }
  };

  const addNotification = (data: {
    source: NotificationItem['source'];
    sender: string;
    message: string;
    category: NotificationItem['category'];
    urgency: number;
    baseImportance: number;
    deadlineHours: number;
  }): NotificationItem => {
    const created = MockNotificationService.addNotification(data);
    setNotifications(prev => [created, ...prev]);

    // Append to activity log
    const newLog: QueueActivityLog = {
      id: `log-${Date.now()}`,
      timestamp: new Date().toISOString(),
      type: 'added',
      message: `Enqueued ${created.id} from ${created.source} with score ${created.priorityScore} [Simulated]`,
      notificationId: created.id
    };
    setActivityLogs(prev => [newLog, ...prev.slice(0, 19)]);

    return created;
  };

  const deleteNotification = (id: string) => {
    const updated = MockNotificationService.deleteNotification(id);
    setNotifications(updated);

    const newLog: QueueActivityLog = {
      id: `log-${Date.now()}`,
      timestamp: new Date().toISOString(),
      type: 'status_change',
      message: `Removed ${id} from client records [Simulated]`,
      notificationId: id
    };
    setActivityLogs(prev => [newLog, ...prev.slice(0, 19)]);
  };

  const updateStatus = (id: string, status: NotificationStatus) => {
    const updated = MockNotificationService.updateStatus(id, status);
    setNotifications(updated);

    const newLog: QueueActivityLog = {
      id: `log-${Date.now()}`,
      timestamp: new Date().toISOString(),
      type: 'status_change',
      message: `Updated ${id} status to ${status.toUpperCase()} [Simulated]`,
      notificationId: id
    };
    setActivityLogs(prev => [newLog, ...prev.slice(0, 19)]);
  };

  const resetDemoData = () => {
    const fresh = MockNotificationService.resetToDefault();
    setNotifications(fresh);

    const resetLog: QueueActivityLog = {
      id: `log-${Date.now()}`,
      timestamp: new Date().toISOString(),
      type: 'reset',
      message: 'Demo dataset restored to original 25 sample notifications'
    };
    setActivityLogs([resetLog, ...INITIAL_LOGS]);
  };

  const getNotificationById = (id: string): NotificationItem | undefined => {
    return notifications.find(item => item.id === id);
  };

  const stats: NotificationStats = useMemo(() => {
    const total = notifications.length;
    let pending = 0;
    let processing = 0;
    let processed = 0;
    let failed = 0;
    let scoreSum = 0;

    for (const item of notifications) {
      if (item.status === 'pending') pending++;
      else if (item.status === 'processing') processing++;
      else if (item.status === 'processed') processed++;
      else if (item.status === 'failed') failed++;
      scoreSum += item.priorityScore;
    }

    const avgPriority = total > 0 ? Math.round((scoreSum / total) * 10) / 10 : 0;
    // Simulated throughput figure clearly identified
    const simulatedThroughput = '128 items / sec';

    return {
      total,
      pending,
      processing,
      processed,
      failed,
      avgPriority,
      simulatedThroughput
    };
  }, [notifications]);

  return (
    <NotificationContext.Provider
      value={{
        notifications,
        stats,
        activityLogs,
        tablePageSize,
        setTablePageSize,
        addNotification,
        deleteNotification,
        updateStatus,
        resetDemoData,
        getNotificationById
      }}
    >
      {children}
    </NotificationContext.Provider>
  );
};

export function useNotifications(): NotificationContextType {
  const context = useContext(NotificationContext);
  if (!context) {
    throw new Error('useNotifications must be used within a NotificationProvider');
  }
  return context;
}
