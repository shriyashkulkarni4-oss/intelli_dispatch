import {
  AvailabilityMode,
  AvailabilityState,
  BenchmarkResponse,
  ContactRoleAssignment,
  DaaInsightsReport,
  DeliveryConfig,
  DispatchBatchResult,
  LogCompressionReport,
  MetricsSnapshot,
  NotificationResponse,
  ProcessingLogEntry,
  QueueStatusResponse,
  RankedNotification,
  RankingLens,
  SystemIntegrationsStatus,
  WorkspaceUserView,
} from '../types/notification';

async function requestJson<T>(url: string, options?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    headers: {
      'Content-Type': 'application/json',
      ...(options?.headers || {}),
    },
    ...options,
  });

  if (!response.ok) {
    let errorMessage = `Request failed (${response.status})`;
    try {
      const payload = await response.json();
      if (payload?.error) errorMessage = payload.error;
      else if (payload?.message) errorMessage = payload.message;
    } catch {
      // ignore JSON parse failure
    }
    throw new Error(errorMessage);
  }

  return response.json() as Promise<T>;
}

export const api = {
  getHealth: () =>
    requestJson<{ status: string; priorityServiceHealthy: boolean }>('/api/health'),

  getAvailability: (owner?: string) => {
    const query = owner ? `?owner=${encodeURIComponent(owner)}` : '';
    return requestJson<AvailabilityState>(`/api/availability${query}`);
  },

  updateAvailability: (
    payload: {
      mode?: AvailabilityMode;
      statusNote?: string;
      busyThreshold?: number;
      focusThreshold?: number;
      dndThreshold?: number;
      vipSenders?: string[];
      platformWeights?: Record<string, number>;
    },
    owner?: string
  ) => {
    const query = owner ? `?owner=${encodeURIComponent(owner)}` : '';
    return requestJson<AvailabilityState>(`/api/availability${query}`, {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  getRankedNotifications: (
    lens: RankingLens = 'smart',
    platform = 'all',
    recipient?: string,
    owner?: string
  ) => {
    const params = new URLSearchParams({ lens, platform });
    if (recipient) params.set('recipient', recipient);
    if (owner) params.set('owner', owner);
    return requestJson<RankedNotification[]>(`/api/notifications/ranked?${params.toString()}`);
  },

  getDaaInsights: (
    platform = 'all',
    budgetMs = 150,
    k = 3,
    recipient?: string,
    owner?: string
  ) => {
    const params = new URLSearchParams({
      platform,
      budgetMs: String(budgetMs),
      k: String(k),
    });
    if (recipient) params.set('recipient', recipient);
    if (owner) params.set('owner', owner);
    return requestJson<DaaInsightsReport>(`/api/notifications/daa-insights?${params.toString()}`);
  },

  submitNotification: (payload: {
    platform: string;
    sender: string;
    message: string;
    senderType?: string;
    category?: string;
    urgency?: number;
    baseImportance?: number;
    deadlineHours?: number;
    recipientUser?: string;
    externalId?: string;
  }) =>
    requestJson<NotificationResponse>('/api/notifications?autoProcess=true', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  registerWorkspaceUser: (payload: { name: string; email: string }) =>
    requestJson<WorkspaceUserView>('/api/users/register', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  searchWorkspaceUsers: (query: string) =>
    requestJson<WorkspaceUserView[]>(
      `/api/users/search?q=${encodeURIComponent(query)}`
    ),

  getContactsWithRoles: (ownerEmail: string) =>
    requestJson<WorkspaceUserView[]>(
      `/api/contacts?owner=${encodeURIComponent(ownerEmail)}`
    ),

  assignContactRole: (payload: {
    ownerEmail: string;
    contactEmail: string;
    contactName: string;
    role: string;
  }) =>
    requestJson<ContactRoleAssignment>('/api/contacts/role', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  getSystemIntegrations: () =>
    requestJson<SystemIntegrationsStatus>('/api/system/integrations'),

  updateSystemIntegrations: (payload: {
    aiProvider?: string;
    aiApiKey?: string;
    aiModel?: string;
    firebaseDatabaseUrl?: string;
    firebaseAuthToken?: string;
  }) =>
    requestJson<SystemIntegrationsStatus>('/api/system/integrations', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  clearNotifications: (recipient?: string) => {
    const query = recipient ? `?recipient=${encodeURIComponent(recipient)}` : '';
    return requestJson<{ status: string }>(`/api/notifications${query}`, {
      method: 'DELETE',
    });
  },

  getQueueStatus: () => requestJson<QueueStatusResponse>('/api/queue/status'),

  enqueuePrioritized: () =>
    requestJson<{ enqueued: number; queue: QueueStatusResponse }>(
      '/api/queue/enqueue',
      { method: 'POST' }
    ),

  simulateAll: (count = 3) =>
    requestJson<unknown>(`/api/simulate/all?count=${count}`, {
      method: 'POST',
    }),

  switchQueueStrategy: (strategy: string) =>
    requestJson<QueueStatusResponse>(
      `/api/queue/strategy/${encodeURIComponent(strategy)}`,
      { method: 'POST' }
    ),

  dispatchQueue: (autoEnqueue = true, all = true) =>
    requestJson<DispatchBatchResult>(
      `/api/delivery/dispatch?autoEnqueue=${autoEnqueue}&all=${all}`,
      { method: 'POST' }
    ),

  getDeliveryConfig: () => requestJson<DeliveryConfig>('/api/delivery/config'),

  updateDeliveryConfig: (payload: Partial<DeliveryConfig>) =>
    requestJson<DeliveryConfig>('/api/delivery/config', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  getMetrics: () => requestJson<MetricsSnapshot>('/api/metrics'),

  getLogs: () => requestJson<ProcessingLogEntry[]>('/api/logs'),

  compressLogs: () =>
    requestJson<LogCompressionReport>('/api/logs/compress', {
      method: 'POST',
    }),

  runBenchmark: (payload: {
    module: string;
    strategy?: string;
    workload?: string;
    n: number;
    batchSize?: number;
    workers?: number;
    k?: number;
    budgetMs?: number;
    warmupRuns?: number;
    measuredRuns?: number;
    timeoutMs?: number;
  }) =>
    requestJson<BenchmarkResponse>('/api/benchmark', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
};
