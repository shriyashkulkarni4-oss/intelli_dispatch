import React, { useState, useMemo } from 'react';
import {
  Layers,
  Clock,
  CheckCircle2,
  XCircle,
  Activity,
  Info,
  Eye,
  Cpu,
  RefreshCw
} from 'lucide-react';
import { useNotifications } from '../state/NotificationProvider';
import { KpiCard } from '../components/cards/KpiCard';
import { StatusBadge } from '../components/feedback/StatusBadge';
import { PriorityBadge } from '../components/cards/PriorityBadge';
import { NotificationDetailModal } from '../components/dialogs/NotificationDetailModal';
import { NotificationItem, SchedulingStrategy, StrategyInfo } from '../types/notification';
import { formatRelativeTime } from '../utils/formatters';

const STRATEGIES: Record<SchedulingStrategy, StrategyInfo> = {
  fifo: {
    id: 'fifo',
    name: 'First-In First-Out (FIFO)',
    complexity: 'Enqueue O(1) • Dequeue O(1)',
    shortDescription: 'Standard linear queue servicing tasks strictly by ingestion arrival time.',
    detailedDescription:
      'FIFO does not inspect or evaluate notification urgency or importance scores. Tasks are placed at the tail of the buffer and consumed from the head. While computationally trivial with O(1) amortized operations, high-priority system alerts can be blocked behind low-importance background emails.'
  },
  sorted_list: {
    id: 'sorted_list',
    name: 'Sorted Linked / Array List',
    complexity: 'Insert O(n) • Extract-Max O(1)',
    shortDescription: 'Maintains an ordered sequence by continuous re-sorting upon insertion.',
    detailedDescription:
      'In a sorted list, every newly arriving notification requires linear search or shift operations to find its rank position, yielding O(n) insertion overhead. Dequeuing the highest-priority item is O(1). Under high ingestion bursts, the insertion cost degrades throughput significantly.'
  },
  binary_heap: {
    id: 'binary_heap',
    name: 'Binary Heap Priority Queue (Recommended)',
    complexity: 'Insert O(log n) • Extract-Max O(log n)',
    shortDescription: 'Complete binary tree structure satisfying the max-heap ordering property.',
    detailedDescription:
      'The binary max-heap represents the core architectural milestone of this DAA project. It balances insertion and extraction complexity at O(log n). Root node always holds the highest priority notification, enabling immediate dispatch even under hundreds of thousands of concurrent notifications.'
  }
};

export const QueueMonitorPage: React.FC = () => {
  const { notifications, stats, activityLogs, updateStatus } = useNotifications();

  const [selectedStrategy, setSelectedStrategy] = useState<SchedulingStrategy>('binary_heap');
  const [selectedNotification, setSelectedNotification] = useState<NotificationItem | null>(null);

  // Filter queue items: pending and processing notifications
  const queuedItems = useMemo(() => {
    const active = notifications.filter(n => n.status === 'pending' || n.status === 'processing');
    // For illustrative display: if binary_heap or sorted_list, order by priority score desc; if fifo, order by createdAt asc
    if (selectedStrategy === 'fifo') {
      return [...active].sort((a, b) => new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime());
    }
    return [...active].sort((a, b) => b.priorityScore - a.priorityScore);
  }, [notifications, selectedStrategy]);

  const strategy = STRATEGIES[selectedStrategy];

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-2 border-b border-sand-border">
        <div>
          <div className="flex items-center gap-2">
            <h2 className="text-xl sm:text-2xl font-bold text-sand-text">
              Queue Monitor
            </h2>
            <span className="text-[11px] font-medium px-2 py-0.5 rounded-full bg-sand-surface-secondary text-sand-text-secondary border border-sand-border">
              Simulated Dispatch Buffer
            </span>
          </div>
          <p className="text-xs sm:text-sm text-sand-text-secondary mt-1">
            Real-time inspection of active dispatch queues and scheduling strategy configurations.
          </p>
        </div>
      </div>

      {/* Summary KPI Cards */}
      <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-3 sm:gap-4">
        <KpiCard
          label="Total In Queue"
          value={stats.pending + stats.processing}
          description="Active buffer capacity"
          icon={Layers}
        />
        <KpiCard
          label="Pending"
          value={stats.pending}
          description="Awaiting scheduling"
          icon={Clock}
          variant="warning"
        />
        <KpiCard
          label="Processing"
          value={stats.processing}
          description="In flight dispatch"
          icon={Cpu}
          variant="info"
        />
        <KpiCard
          label="Completed"
          value={stats.processed}
          description="Successfully sent"
          icon={CheckCircle2}
          variant="success"
        />
        <KpiCard
          label="Failed"
          value={stats.failed}
          description="Dispatch errors"
          icon={XCircle}
          variant="danger"
        />
      </div>

      {/* Strategy Selector Panel */}
      <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-2 border-b border-sand-border">
          <div>
            <h3 className="text-sm font-semibold text-sand-text">
              Dispatch Strategy Selector
            </h3>
            <p className="text-xs text-sand-text-secondary">
              Evaluate DAA queue ordering algorithms (Informational Preview for Phase 1)
            </p>
          </div>
          <span className="text-[11px] px-2 py-0.5 rounded bg-sand-surface-secondary text-sand-text-secondary border border-sand-border flex items-center gap-1 self-start sm:self-auto">
            <Info className="w-3.5 h-3.5" /> Strategy Selection Active
          </span>
        </div>

        {/* Strategy Selector Buttons */}
        <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
          {(Object.keys(STRATEGIES) as SchedulingStrategy[]).map(key => {
            const st = STRATEGIES[key];
            const isSelected = selectedStrategy === key;
            return (
              <button
                key={key}
                type="button"
                onClick={() => setSelectedStrategy(key)}
                className={`p-3 rounded-lg border text-left transition-all ${
                  isSelected
                    ? 'border-sand-accent bg-sand-accent-soft/30 ring-1 ring-sand-accent/30'
                    : 'border-sand-border bg-sand-surface hover:border-sand-border-strong hover:bg-sand-surface-secondary/20'
                }`}
              >
                <div className="flex items-center justify-between mb-1">
                  <span className="text-xs font-semibold text-sand-text">
                    {st.name}
                  </span>
                  {isSelected && (
                    <span className="w-2 h-2 rounded-full bg-sand-accent" />
                  )}
                </div>
                <span className="font-mono text-[10px] text-sand-accent font-semibold block mb-1">
                  {st.complexity}
                </span>
                <p className="text-[11px] text-sand-text-secondary line-clamp-2">
                  {st.shortDescription}
                </p>
              </button>
            );
          })}
        </div>

        {/* Active Strategy Detail Explanation */}
        <div className="p-3.5 rounded-lg bg-sand-surface-secondary/40 border border-sand-border text-xs text-sand-text leading-relaxed">
          <div className="flex items-start gap-2">
            <Info className="w-4 h-4 text-sand-accent flex-shrink-0 mt-0.5" />
            <div>
              <span className="font-semibold block mb-1">
                {strategy.name} — Algorithmic Architecture
              </span>
              <p className="text-sand-text-secondary mb-2">
                {strategy.detailedDescription}
              </p>
              <div className="p-2 rounded bg-amber-500/10 border border-amber-500/20 text-amber-900 dark:text-amber-200 text-[11px]">
                <strong>Phase 1 Restriction:</strong> The selector updates client-side preview ordering and educational notes. Actual execution engines (Heapify, worker concurrency, and live dispatch) will be implemented in Phase 2.
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Main Grid: Queue Table on Left, Simulated Feed on Right */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Queue Activity Table */}
        <div className="lg:col-span-2 bg-sand-surface border border-sand-border rounded-lg shadow-subtle overflow-hidden flex flex-col justify-between">
          <div className="p-4 border-b border-sand-border flex items-center justify-between">
            <div>
              <h3 className="text-sm font-semibold text-sand-text">
                Active Queue Items ({queuedItems.length})
              </h3>
              <p className="text-xs text-sand-text-secondary">
                Order represents illustrative priority dispatch sequence under {strategy.name}
              </p>
            </div>
          </div>

          <div className="overflow-x-auto flex-1">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="border-b border-sand-border bg-sand-surface-secondary/40 text-sand-text-secondary uppercase text-[11px] tracking-wider">
                  <th className="py-2.5 px-3 font-semibold text-center w-12">Pos</th>
                  <th className="py-2.5 px-3 font-semibold">ID</th>
                  <th className="py-2.5 px-3 font-semibold">Source</th>
                  <th className="py-2.5 px-3 font-semibold">Message Preview</th>
                  <th className="py-2.5 px-3 font-semibold">Score</th>
                  <th className="py-2.5 px-3 font-semibold">Status</th>
                  <th className="py-2.5 px-3 font-semibold">Enqueued</th>
                  <th className="py-2.5 px-3 font-semibold text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-sand-border">
                {queuedItems.map((item, index) => (
                  <tr
                    key={item.id}
                    onClick={() => setSelectedNotification(item)}
                    className="hover:bg-sand-surface-secondary/30 cursor-pointer transition-colors"
                  >
                    <td className="py-2.5 px-3 font-bold text-center text-sand-text-secondary tabular-nums">
                      #{index + 1}
                    </td>
                    <td className="py-2.5 px-3 font-mono font-medium text-sand-text">
                      {item.id}
                    </td>
                    <td className="py-2.5 px-3 font-medium text-sand-text">
                      {item.source}
                    </td>
                    <td className="py-2.5 px-3 max-w-[180px] truncate text-sand-text-secondary" title={item.message}>
                      {item.message}
                    </td>
                    <td className="py-2.5 px-3">
                      <PriorityBadge score={item.priorityScore} showTier={false} />
                    </td>
                    <td className="py-2.5 px-3">
                      <StatusBadge status={item.status} size="sm" />
                    </td>
                    <td className="py-2.5 px-3 text-sand-text-secondary tabular-nums whitespace-nowrap">
                      {formatRelativeTime(item.createdAt)}
                    </td>
                    <td className="py-2.5 px-3 text-right">
                      <button
                        onClick={e => {
                          e.stopPropagation();
                          setSelectedNotification(item);
                        }}
                        className="p-1 rounded text-sand-text-secondary hover:text-sand-text hover:bg-sand-muted/30 transition-colors"
                        title="View Details"
                      >
                        <Eye className="w-4 h-4" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div className="p-3 border-t border-sand-border bg-sand-surface-secondary/20 text-[11px] text-sand-text-secondary italic">
            * Note: Queue position is illustrative and demonstrates how tasks arrange based on the chosen strategy.
          </div>
        </div>

        {/* Simulated Activity Feed */}
        <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle flex flex-col justify-between">
          <div>
            <div className="flex items-center justify-between mb-3 pb-2 border-b border-sand-border">
              <div className="flex items-center gap-2">
                <Activity className="w-4 h-4 text-sand-accent" />
                <h3 className="text-sm font-semibold text-sand-text">
                  Queue Event Feed
                </h3>
              </div>
              <span className="text-[10px] font-semibold text-sand-text-secondary uppercase tracking-wider">
                Simulated
              </span>
            </div>

            <p className="text-xs text-sand-text-secondary mb-3">
              Synthetic audit events reflecting client-side queue mutations.
            </p>

            <div className="space-y-3">
              {activityLogs.map(log => (
                <div
                  key={log.id}
                  className="p-2.5 rounded bg-sand-surface-secondary/40 border border-sand-border text-xs space-y-1"
                >
                  <div className="flex items-center justify-between text-[10px] text-sand-text-secondary">
                    <span className="font-mono uppercase font-semibold text-sand-accent">
                      {log.type.replace('_', ' ')}
                    </span>
                    <span className="tabular-nums">
                      {formatRelativeTime(log.timestamp)}
                    </span>
                  </div>
                  <p className="text-sand-text font-medium leading-snug">
                    {log.message}
                  </p>
                </div>
              ))}
            </div>
          </div>

          <div className="mt-4 pt-3 border-t border-sand-border text-[11px] text-sand-text-secondary flex items-center gap-1.5">
            <RefreshCw className="w-3.5 h-3.5 text-sand-accent" />
            <span>Simulated feed does not connect to Kafka or WebSocket server.</span>
          </div>
        </div>
      </div>

      {/* Detail Modal */}
      <NotificationDetailModal
        notification={selectedNotification}
        isOpen={Boolean(selectedNotification)}
        onClose={() => setSelectedNotification(null)}
        onUpdateStatus={(id, st) => {
          updateStatus(id, st);
          if (selectedNotification && selectedNotification.id === id) {
            setSelectedNotification(prev => prev ? { ...prev, status: st } : null);
          }
        }}
      />
    </div>
  );
};
