import React, { useEffect, useState } from 'react';
import { Layers, Play, ArrowUpCircle, Cpu, Activity, Save } from 'lucide-react';
import { useNotifications } from '../state/NotificationProvider';
import { api } from '../services/api';
import { KpiCard } from '../components/cards/KpiCard';

const STRATEGY_DETAILS: Record<
  string,
  { short: string; label: string; complexity: string; note: string }
> = {
  CUSTOM_BINARY_HEAP: {
    short: 'Custom Binary Heap',
    label: 'Custom Binary Heap (Pure Java)',
    complexity: 'Insert O(log N) · Extract-Max O(log N) · Floyd Build O(N)',
    note: 'Hand-written siftUp/siftDown array-backed max-heap.',
  },
  HEAP_PRIORITY_QUEUE: {
    short: 'Java PriorityQueue',
    label: 'Java PriorityQueue (Binary Heap)',
    complexity: 'Insert O(log N) · Extract-Max O(log N)',
    note: 'JDK standard library binary heap baseline.',
  },
  SORTED_LIST: {
    short: 'Sorted List',
    label: 'Sorted List (Binary Search + Shift)',
    complexity: 'Insert O(N) · Extract-Max O(1)',
    note: 'Maintains sorted ArrayList; degrades quadratically on bursts.',
  },
  FIFO: {
    short: 'FIFO Queue',
    label: 'FIFO Queue (ArrayDeque)',
    complexity: 'Insert O(1) · Dequeue O(1)',
    note: 'Strict arrival order; ignores priority score & deadline.',
  },
};

export const QueueMonitorPage: React.FC = () => {
  const {
    queueStatus,
    deliveryConfig,
    liveLogs,
    switchStrategy,
    dispatchAll,
    refreshAll,
  } = useNotifications();

  const [workers, setWorkers] = useState(deliveryConfig?.workerCount ?? 4);
  const [batchSize, setBatchSize] = useState(deliveryConfig?.batchSize ?? 100);
  const [maxRetries, setMaxRetries] = useState(deliveryConfig?.maxRetries ?? 3);
  const [failureRate, setFailureRate] = useState(deliveryConfig?.failureRate ?? 0);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!deliveryConfig) return;
    setWorkers(deliveryConfig.workerCount);
    setBatchSize(deliveryConfig.batchSize);
    setMaxRetries(deliveryConfig.maxRetries);
    setFailureRate(deliveryConfig.failureRate);
  }, [deliveryConfig]);

  const handleEnqueue = async () => {
    await api.enqueuePrioritized();
    await refreshAll();
  };

  const handleSimulate = async () => {
    await api.simulateAll(3);
    await refreshAll();
  };

  const handleSaveConfig = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await api.updateDeliveryConfig({
        workerCount: workers,
        batchSize,
        maxRetries,
        failureRate,
      });
      await refreshAll();
    } finally {
      setSaving(false);
    }
  };

  const activeKey = queueStatus?.activeStrategy || 'CUSTOM_BINARY_HEAP';
  const activeStrategyLabel = STRATEGY_DETAILS[activeKey]?.short || activeKey;

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <KpiCard
          label="Active Queue Strategy"
          value={activeStrategyLabel}
          description="Live Stage 5 scheduler"
          icon={Layers}
        />
        <KpiCard
          label="Queue Depth"
          value={queueStatus?.queuedCount ?? 0}
          description={`Max observed: ${queueStatus?.maxObservedSize ?? 0}`}
          icon={ArrowUpCircle}
        />
        <KpiCard
          label="Enqueued / Dequeued"
          value={`${queueStatus?.totalEnqueued ?? 0} / ${queueStatus?.totalDequeued ?? 0}`}
          description="Auto-dispatched in real time"
          icon={Activity}
        />
        <KpiCard
          label="Worker Pool"
          value={`${deliveryConfig?.workerCount ?? 4} threads`}
          description={`Batch size: ${deliveryConfig?.batchSize ?? 100}`}
          icon={Cpu}
        />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="bg-sand-surface border border-sand-border rounded-xl p-5 shadow-subtle space-y-4">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <h3 className="text-sm font-bold text-sand-text">
              Select DAA Queue Strategy
            </h3>
            <div className="flex flex-wrap gap-2">
              <button
                onClick={handleSimulate}
                className="px-3 py-1.5 rounded-lg text-xs font-semibold bg-sand-surface-secondary border border-sand-border hover:bg-sand-muted/50 text-sand-text"
                title="Generate 18 simulated notifications (3 per platform) in PRIORITIZED state"
              >
                Simulate Batch (18)
              </button>
              <button
                onClick={handleEnqueue}
                className="px-3 py-1.5 rounded-lg text-xs font-semibold bg-sand-surface-secondary border border-sand-border hover:bg-sand-muted/50 text-sand-text"
              >
                Enqueue Pending
              </button>
              <button
                onClick={() => dispatchAll()}
                className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-lg text-xs font-semibold bg-sand-accent text-white hover:opacity-90"
              >
                <Play className="w-3.5 h-3.5" />
                Dispatch All
              </button>
            </div>
          </div>

          <div className="space-y-2.5">
            {(queueStatus?.availableStrategies || Object.keys(STRATEGY_DETAILS)).map(key => {
              const info = STRATEGY_DETAILS[key];
              const active = queueStatus?.activeStrategy === key;
              return (
                <button
                  key={key}
                  onClick={() => switchStrategy(key)}
                  className={`w-full text-left p-3.5 rounded-lg border transition-all ${
                    active
                      ? 'border-sand-accent bg-sand-accent/10 ring-1 ring-sand-accent'
                      : 'border-sand-border bg-sand-surface-secondary/40 hover:bg-sand-surface-secondary'
                  }`}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-bold text-sand-text">
                      {info?.label || key}
                    </span>
                    {active && (
                      <span className="text-[10px] font-semibold uppercase text-sand-accent">
                        Active
                      </span>
                    )}
                  </div>
                  {info && (
                    <>
                      <p className="text-[11px] font-mono text-sand-accent mt-1">
                        {info.complexity}
                      </p>
                      <p className="text-[11px] text-sand-text-secondary mt-0.5">
                        {info.note}
                      </p>
                    </>
                  )}
                </button>
              );
            })}
          </div>
        </div>

        <div className="space-y-6">
          <form
            onSubmit={handleSaveConfig}
            className="bg-sand-surface border border-sand-border rounded-xl p-5 shadow-subtle space-y-4"
          >
            <h3 className="text-sm font-bold text-sand-text">
              Worker Pool &amp; Retry Configuration
            </h3>

            <div className="grid grid-cols-2 gap-3 text-xs">
              <div>
                <label className="block font-semibold text-sand-text mb-1">
                  Worker Threads
                </label>
                <input
                  type="number"
                  min={1}
                  max={32}
                  value={workers}
                  onChange={e => setWorkers(Number(e.target.value))}
                  className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
                />
              </div>
              <div>
                <label className="block font-semibold text-sand-text mb-1">
                  Batch Size
                </label>
                <input
                  type="number"
                  min={1}
                  max={5000}
                  value={batchSize}
                  onChange={e => setBatchSize(Number(e.target.value))}
                  className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
                />
              </div>
              <div>
                <label className="block font-semibold text-sand-text mb-1">
                  Max Retries
                </label>
                <input
                  type="number"
                  min={0}
                  max={10}
                  value={maxRetries}
                  onChange={e => setMaxRetries(Number(e.target.value))}
                  className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
                />
              </div>
              <div>
                <label className="block font-semibold text-sand-text mb-1">
                  Failure Rate (0.0 – 1.0)
                </label>
                <input
                  type="number"
                  min={0}
                  max={1}
                  step={0.05}
                  value={failureRate}
                  onChange={e => setFailureRate(Number(e.target.value))}
                  className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={saving}
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-semibold bg-sand-accent text-white hover:opacity-90 disabled:opacity-50"
            >
              <Save className="w-3.5 h-3.5" />
              {saving ? 'Updating...' : 'Apply Worker Config'}
            </button>
          </form>

          <div className="bg-sand-surface border border-sand-border rounded-xl p-5 shadow-subtle space-y-3">
            <h3 className="text-sm font-bold text-sand-text">
              Real-Time Event Stream (SSE)
            </h3>
            <div className="space-y-2 max-h-60 overflow-y-auto text-xs">
              {liveLogs.length === 0 ? (
                <p className="text-sand-text-secondary">
                  Events appear here live as messages arrive and get processed.
                </p>
              ) : (
                liveLogs.map(log => (
                  <div
                    key={log.id}
                    className="p-2.5 rounded-lg bg-sand-surface-secondary/50 border border-sand-border flex items-start justify-between gap-2"
                  >
                    <span className="text-sand-text">{log.message}</span>
                    <span className="text-[10px] font-mono text-sand-text-secondary flex-shrink-0">
                      {new Date(log.timestamp).toLocaleTimeString()}
                    </span>
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
