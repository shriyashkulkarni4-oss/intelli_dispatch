export type PriorityTier = 'critical' | 'high' | 'medium' | 'low';

export type PlatformId =
  | 'whatsapp'
  | 'telegram'
  | 'gmail'
  | 'linkedin'
  | 'github'
  | 'instagram'
  | 'x'
  | string;

export interface WorkspaceUserView {
  name: string;
  email: string;
  availabilityMode: AvailabilityMode;
  statusNote: string;
  lastSeenAt: string;
  assignedRole?: string;
}

export interface ContactRoleAssignment {
  contactEmail: string;
  contactName: string;
  role: string;
}

export interface SystemIntegrationsStatus {
  aiConfigured: boolean;
  aiProvider: string;
  aiModel: string;
  firebaseConfigured: boolean;
  firebaseHost: string;
}

export type BackendNotificationStatus =
  | 'RECEIVED'
  | 'PRIORITIZED'
  | 'QUEUED'
  | 'PROCESSING'
  | 'SENT'
  | 'FAILED';

export type AvailabilityMode = 'AVAILABLE' | 'BUSY' | 'FOCUS_MODE' | 'DND';

export type RankingLens = 'smart' | 'priority' | 'edf' | 'knapsack' | 'fifo';

export interface DaaInsightsReport {
  itemCount: number;
  heapTopId: number | null;
  heapTopScore: number;
  priorityInversions: number;
  quickselectTopKIds: number[];
  edfMaxLatenessMs: number;
  edfMissedDeadlines: number;
  knapsackBudgetMs: number;
  knapsackSelectedIds: number[];
  knapsackTotalValue: number;
  knapsackTotalCostMs: number;
}

export type QueueStrategyName =
  | 'CUSTOM_BINARY_HEAP'
  | 'HEAP_PRIORITY_QUEUE'
  | 'SORTED_LIST'
  | 'FIFO';

export interface PriorityBreakdown {
  baseScore: number;
  effectiveScore: number;
  urgencyPoints: number;
  senderPoints: number;
  deadlinePoints: number;
  platformPoints: number;
  availabilityAdjustment: number;
  vipSender: boolean;
  deferredByAvailability: boolean;
  availabilityDecision: string;
  reasons: string[];
}

export interface RankedNotification {
  id: number;
  platform: PlatformId;
  externalId: string | null;
  sender: string;
  message: string;
  sourceType: string;
  senderType: string;
  category: string;
  urgency: number;
  baseImportance: number;
  deadlineHours: number;
  priorityScore: number;
  status: BackendNotificationStatus;
  attempts: number;
  failureReason: string | null;
  processingCostMs: number;
  channel: string;
  recipientUser: string;
  createdAt: string;
  prioritizedAt: string | null;
  processedAt: string | null;
  ratingSource: string | null;
  aiReason: string | null;
  breakdown: PriorityBreakdown;
}

export interface NotificationResponse {
  id: number;
  platform: string;
  externalId: string | null;
  sender: string;
  message: string;
  sourceType: string;
  senderType: string;
  category: string;
  urgency: number;
  baseImportance: number;
  deadlineHours: number;
  priorityScore: number;
  status: BackendNotificationStatus;
  attempts: number;
  failureReason: string | null;
  processingCostMs: number;
  channel: string;
  recipientUser: string;
  createdAt: string;
  prioritizedAt: string | null;
  processedAt: string | null;
  duplicate: boolean;
  priorityFallbackUsed: boolean;
}

export interface AvailabilityState {
  mode: AvailabilityMode;
  statusNote: string;
  busyThreshold: number;
  focusThreshold: number;
  dndThreshold: number;
  vipSenders: string[];
  platformWeights: Record<string, number>;
  updatedAt: string;
}

export interface QueueItemView {
  id: number;
  priorityScore: number;
  createdAt: string;
  processingCostMs: number;
  channel: string;
  recipientUser: string;
}

export interface QueueStatusResponse {
  activeStrategy: QueueStrategyName;
  availableStrategies: QueueStrategyName[];
  queuedCount: number;
  maxObservedSize: number;
  totalEnqueued: number;
  totalDequeued: number;
  topItem: QueueItemView | null;
  statusCounts: Record<BackendNotificationStatus, number>;
}

export interface DeliveryConfig {
  workerCount: number;
  batchSize: number;
  maxRetries: number;
  simulatedLatencyMs: number;
  failureRate: number;
  telegramOutboundEnabled: boolean;
  telegramOutboundReady: boolean;
  sseSubscribers: number;
}

export interface DispatchBatchResult {
  workerCount: number;
  batchSizeRequested: number;
  dispatched: number;
  sent: number;
  failed: number;
  totalAttempts: number;
  elapsedMs: number;
  processedItems: NotificationResponse[];
}

export interface MetricsSnapshot {
  totalProcessed: number;
  sentCount: number;
  failedCount: number;
  throughputPerSec: number;
  avgQueueWaitMs: number;
  avgProcessingTimeMs: number;
  maxQueueSize: number;
  activeQueueStrategy: string;
  storedLogCount: number;
  lastCompressionRatio: number;
}

export interface ProcessingLogEntry {
  id: number;
  notificationId: number;
  platform: string;
  status: BackendNotificationStatus | string;
  attempts: number;
  queueWaitMs: number;
  processingTimeMs: number;
  failureReason: string | null;
  loggedAt: string;
}

export interface LogCompressionReport {
  logEntriesCompressed: number;
  originalBytes: number;
  compressedDataBytes: number;
  headerBytes: number;
  totalCompressedBytes: number;
  huffmanEncodedBits: number;
  fixedWidthBaselineBits: number;
  dataCompressionRatio: number;
  totalCompressionRatio: number;
  spaceSavingsPercent: number;
  roundtripVerified: boolean;
}

export interface BenchmarkResponse {
  module: string;
  strategy: string;
  workload: string;
  n: number;
  batchSize: number;
  workers: number;
  status: string;
  warmupRuns: number;
  measuredRuns: number;
  meanTimeMs: number;
  stdevTimeMs: number;
  runTimesMs: number[];
  meanThroughputPerSec: number;
  stdevThroughputPerSec: number;
  avgQueueWaitMs: number;
  avgProcessingTimeMs: number;
  maxQueueSize: number;
  extraMetrics: Record<string, unknown>;
}

export interface LiveEventLog {
  id: string;
  timestamp: string;
  kind: 'ingested' | 'dispatched' | 'availability' | 'connector' | 'system';
  message: string;
  platform?: string;
}
