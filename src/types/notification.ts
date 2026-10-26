export type NotificationSource = 
  | 'Email' 
  | 'GitHub' 
  | 'College Portal' 
  | 'Chat' 
  | 'System Alert' 
  | 'Other';

export type NotificationCategory = 
  | 'Academic' 
  | 'Development' 
  | 'Personal' 
  | 'System' 
  | 'General';

export type NotificationStatus = 
  | 'pending' 
  | 'processing' 
  | 'processed' 
  | 'failed';

export interface NotificationItem {
  id: string;
  source: NotificationSource;
  sender: string;
  message: string;
  category: NotificationCategory;
  urgency: number; // 1 to 5
  baseImportance: number; // 1 to 5
  deadlineHours: number; // e.g. 0 to 72
  priorityScore: number; // 0 to 100 (deterministic mock score)
  status: NotificationStatus;
  createdAt: string; // ISO date string
  processedAt?: string | null;
  failureReason?: string;
}

export type PriorityTier = 'critical' | 'high' | 'medium' | 'low';

export type SchedulingStrategy = 'fifo' | 'sorted_list' | 'binary_heap';

export interface StrategyInfo {
  id: SchedulingStrategy;
  name: string;
  complexity: string;
  shortDescription: string;
  detailedDescription: string;
}

export interface NotificationFilterOptions {
  searchQuery: string;
  source: string;
  category: string;
  status: string;
  priorityTier: string;
}

export interface NotificationSortOptions {
  field: 'createdAt' | 'priorityScore' | 'urgency' | 'deadlineHours' | 'source' | 'status';
  direction: 'asc' | 'desc';
}

export interface QueueActivityLog {
  id: string;
  timestamp: string;
  type: 'added' | 'status_change' | 'refresh' | 'reset';
  message: string;
  notificationId?: string;
}
