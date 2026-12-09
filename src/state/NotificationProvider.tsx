import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
} from 'react';
import { api } from '../services/api';
import { useAuth } from './AuthProvider';
import {
  AvailabilityMode,
  AvailabilityState,
  DaaInsightsReport,
  DeliveryConfig,
  LiveEventLog,
  MetricsSnapshot,
  QueueStatusResponse,
  RankedNotification,
  RankingLens,
  SystemIntegrationsStatus,
} from '../types/notification';

interface InboxStats {
  total: number;
  visibleCount: number;
  deferredCount: number;
  prioritized: number;
  queued: number;
  sent: number;
  failed: number;
  avgScore: number;
}

interface NotificationContextType {
  notifications: RankedNotification[];
  daaInsights: DaaInsightsReport | null;
  availability: AvailabilityState | null;
  queueStatus: QueueStatusResponse | null;
  metrics: MetricsSnapshot | null;
  deliveryConfig: DeliveryConfig | null;
  integrations: SystemIntegrationsStatus | null;
  health: { status: string; priorityServiceHealthy: boolean } | null;
  lens: RankingLens;
  setLens: (lens: RankingLens) => void;
  platformFilter: string;
  setPlatformFilter: (platform: string) => void;
  sseConnected: boolean;
  loading: boolean;
  error: string | null;
  liveLogs: LiveEventLog[];
  stats: InboxStats;
  refreshAll: () => Promise<void>;
  updateAvailability: (payload: {
    mode?: AvailabilityMode;
    statusNote?: string;
    busyThreshold?: number;
    focusThreshold?: number;
    dndThreshold?: number;
    vipSenders?: string[];
    platformWeights?: Record<string, number>;
  }) => Promise<void>;
  dispatchAll: () => Promise<void>;
  switchStrategy: (strategy: string) => Promise<void>;
  clearAllNotifications: () => Promise<void>;
  addLog: (entry: Omit<LiveEventLog, 'id' | 'timestamp'>) => void;
}

const NotificationContext = createContext<NotificationContextType | undefined>(undefined);

export const NotificationProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { user } = useAuth();
  const [notifications, setNotifications] = useState<RankedNotification[]>([]);
  const [daaInsights, setDaaInsights] = useState<DaaInsightsReport | null>(null);
  const [availability, setAvailability] = useState<AvailabilityState | null>(null);
  const [queueStatus, setQueueStatus] = useState<QueueStatusResponse | null>(null);
  const [metrics, setMetrics] = useState<MetricsSnapshot | null>(null);
  const [deliveryConfig, setDeliveryConfig] = useState<DeliveryConfig | null>(null);
  const [integrations, setIntegrations] = useState<SystemIntegrationsStatus | null>(null);
  const [health, setHealth] = useState<{ status: string; priorityServiceHealthy: boolean } | null>(null);
  const [lens, setLens] = useState<RankingLens>('smart');
  const [platformFilter, setPlatformFilter] = useState<string>('all');
  const [sseConnected, setSseConnected] = useState<boolean>(false);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [liveLogs, setLiveLogs] = useState<LiveEventLog[]>([]);

  const recipient = user?.name;
  const owner = user?.email;

  const addLog = useCallback((entry: Omit<LiveEventLog, 'id' | 'timestamp'>) => {
    setLiveLogs(prev => [
      {
        ...entry,
        id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
        timestamp: new Date().toISOString(),
      },
      ...prev.slice(0, 39),
    ]);
  }, []);

  const fetchRankedOnly = useCallback(
    async (activeLens: RankingLens, activePlatform: string) => {
      const [items, insights] = await Promise.all([
        api.getRankedNotifications(activeLens, activePlatform, recipient, owner),
        api.getDaaInsights(activePlatform, 150, 3, recipient, owner),
      ]);
      setNotifications(items);
      setDaaInsights(insights);
    },
    [recipient, owner]
  );

  const refreshAll = useCallback(async () => {
    try {
      setError(null);
      const [
        rankedRes,
        insightsRes,
        availRes,
        queueRes,
        metricsRes,
        delivRes,
        intRes,
        healthRes,
      ] = await Promise.all([
        api.getRankedNotifications(lens, platformFilter, recipient, owner),
        api.getDaaInsights(platformFilter, 150, 3, recipient, owner),
        api.getAvailability(owner),
        api.getQueueStatus(),
        api.getMetrics(),
        api.getDeliveryConfig(),
        api.getSystemIntegrations(),
        api.getHealth(),
      ]);
      setNotifications(rankedRes);
      setDaaInsights(insightsRes);
      setAvailability(availRes);
      setQueueStatus(queueRes);
      setMetrics(metricsRes);
      setDeliveryConfig(delivRes);
      setIntegrations(intRes);
      setHealth(healthRes);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to reach Spring Boot API on :8080');
    } finally {
      setLoading(false);
    }
  }, [lens, platformFilter, recipient, owner]);

  useEffect(() => {
    refreshAll();
  }, [refreshAll]);

  useEffect(() => {
    const es = new EventSource('/api/stream');

    es.addEventListener('connected', () => {
      setSseConnected(true);
    });

    es.addEventListener('ingested', event => {
      try {
        const data = JSON.parse((event as MessageEvent).data);
        addLog({
          kind: 'ingested',
          platform: data.platform,
          message: `New ${String(data.platform).toUpperCase()} message from ${data.sender} (Score ${Math.round(data.priorityScore)}, Due ${data.deadlineHours}h)`,
        });
      } catch {
        // ignore
      }
      fetchRankedOnly(lens, platformFilter).catch(() => {});
      api.getQueueStatus().then(setQueueStatus).catch(() => {});
      api.getMetrics().then(setMetrics).catch(() => {});
    });

    es.addEventListener('notification', event => {
      try {
        const data = JSON.parse((event as MessageEvent).data);
        addLog({
          kind: 'dispatched',
          platform: data.platform,
          message: `Processed #${data.id} (${String(data.platform).toUpperCase()}) -> ${data.status}`,
        });
      } catch {
        // ignore
      }
      fetchRankedOnly(lens, platformFilter).catch(() => {});
      api.getQueueStatus().then(setQueueStatus).catch(() => {});
      api.getMetrics().then(setMetrics).catch(() => {});
    });

    es.onerror = () => {
      setSseConnected(false);
    };

    return () => {
      es.close();
      setSseConnected(false);
    };
  }, [addLog, fetchRankedOnly, lens, platformFilter]);

  const updateAvailability = useCallback(
    async (payload: {
      mode?: AvailabilityMode;
      statusNote?: string;
      busyThreshold?: number;
      focusThreshold?: number;
      dndThreshold?: number;
      vipSenders?: string[];
      platformWeights?: Record<string, number>;
    }) => {
      const updated = await api.updateAvailability(payload, owner);
      setAvailability(updated);
      addLog({
        kind: 'availability',
        message: `Availability / weights updated (${updated.mode.replace('_', ' ')})`,
      });
      await fetchRankedOnly(lens, platformFilter);
    },
    [addLog, fetchRankedOnly, lens, owner, platformFilter]
  );

  const dispatchAll = useCallback(async () => {
    const res = await api.dispatchQueue(true, true);
    addLog({
      kind: 'dispatched',
      message: `Dispatched ${res.dispatched} items (${res.sent} sent, ${res.failed} failed) in ${res.elapsedMs}ms`,
    });
    await refreshAll();
  }, [addLog, refreshAll]);

  const switchStrategy = useCallback(
    async (strategy: string) => {
      const updated = await api.switchQueueStrategy(strategy);
      setQueueStatus(updated);
      addLog({
        kind: 'system',
        message: `Queue strategy switched to ${updated.activeStrategy}`,
      });
      await refreshAll();
    },
    [addLog, refreshAll]
  );

  const clearAllNotifications = useCallback(async () => {
    await api.clearNotifications(recipient);
    addLog({
      kind: 'system',
      message: 'Cleared your inbox notifications',
    });
    await refreshAll();
  }, [addLog, recipient, refreshAll]);

  const stats: InboxStats = useMemo(() => {
    const total = notifications.length;
    let deferredCount = 0;
    let prioritized = 0;
    let queued = 0;
    let sent = 0;
    let failed = 0;
    let sum = 0;
    for (const n of notifications) {
      if (n.breakdown?.deferredByAvailability) deferredCount++;
      if (n.status === 'PRIORITIZED' || n.status === 'RECEIVED') prioritized++;
      else if (n.status === 'QUEUED' || n.status === 'PROCESSING') queued++;
      else if (n.status === 'SENT') sent++;
      else if (n.status === 'FAILED') failed++;
      sum += n.breakdown?.effectiveScore ?? n.priorityScore;
    }
    return {
      total,
      visibleCount: total - deferredCount,
      deferredCount,
      prioritized,
      queued,
      sent,
      failed,
      avgScore: total > 0 ? Math.round((sum / total) * 10) / 10 : 0,
    };
  }, [notifications]);

  return (
    <NotificationContext.Provider
      value={{
        notifications,
        daaInsights,
        availability,
        queueStatus,
        metrics,
        deliveryConfig,
        integrations,
        health,
        lens,
        setLens,
        platformFilter,
        setPlatformFilter,
        sseConnected,
        loading,
        error,
        liveLogs,
        stats,
        refreshAll,
        updateAvailability,
        dispatchAll,
        switchStrategy,
        clearAllNotifications,
        addLog,
      }}
    >
      {children}
    </NotificationContext.Provider>
  );
};

export function useNotifications(): NotificationContextType {
  const ctx = useContext(NotificationContext);
  if (!ctx) {
    throw new Error('useNotifications must be used within a NotificationProvider');
  }
  return ctx;
}
