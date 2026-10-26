import React, { useState } from 'react';
import {
  FlaskConical,
  Play,
  Settings2,
  Sliders,
  Layers,
  Cpu,
  Info,
  Clock,
  Zap,
  BarChart2,
  Table as TableIcon,
  AlertTriangle
} from 'lucide-react';
import { SchedulingStrategy } from '../types/notification';

export const BenchmarkLabPage: React.FC = () => {
  // Interactive configuration state
  const [notificationCount, setNotificationCount] = useState<number>(100000);
  const [strategy, setStrategy] = useState<SchedulingStrategy>('binary_heap');
  const [batchSize, setBatchSize] = useState<number>(500);
  const [workerCount, setWorkerCount] = useState<number>(4);

  // Informational banner trigger if user clicks disabled/info button
  const [showInfoBanner, setShowInfoBanner] = useState(false);

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-2 border-b border-sand-border">
        <div>
          <div className="flex items-center gap-2">
            <h2 className="text-xl sm:text-2xl font-bold text-sand-text">
              Benchmark Lab
            </h2>
            <span className="text-[11px] font-medium px-2 py-0.5 rounded-full bg-sand-surface-secondary text-sand-text-secondary border border-sand-border">
              Experimental Testbed Design
            </span>
          </div>
          <p className="text-xs sm:text-sm text-sand-text-secondary mt-1">
            Configure algorithmic stress-testing parameters for comparative complexity evaluation.
          </p>
        </div>
      </div>

      {/* Notice Banner */}
      <div className="p-4 rounded-lg bg-sand-surface-secondary/50 border border-sand-border text-xs text-sand-text flex items-start gap-3">
        <Info className="w-4 h-4 text-sand-accent flex-shrink-0 mt-0.5" />
        <div className="leading-relaxed">
          <strong className="block font-semibold mb-0.5">
            Phase 1 Notice — Testbed Configuration Mode
          </strong>
          <span>
            The benchmark controls below are interactive for experiment design and parameter planning. To maintain strict academic integrity, <strong>no simulated or fake benchmark numbers are generated</strong>. The actual high-throughput execution harness (measuring microsecond latencies across 10,000 to 1,000,000 elements) will run during Phase 2 engine benchmarking.
          </span>
        </div>
      </div>

      {showInfoBanner && (
        <div className="p-4 rounded-lg bg-amber-500/10 border border-amber-500/30 text-amber-900 dark:text-amber-200 text-xs flex items-start gap-2.5 animate-in fade-in duration-150">
          <AlertTriangle className="w-4 h-4 flex-shrink-0 mt-0.5" />
          <div className="flex-1">
            <span className="font-semibold block mb-0.5">Benchmark Engine Inactive</span>
            <span>
              Real-world execution of {notificationCount.toLocaleString()} notifications requires the Java/C++ native DAA priority queue workers. Execution is intentionally deactivated in Phase 1.
            </span>
          </div>
          <button
            onClick={() => setShowInfoBanner(false)}
            className="text-amber-800 dark:text-amber-300 hover:underline"
          >
            Dismiss
          </button>
        </div>
      )}

      {/* Main Grid: Configuration Form & Planned Metrics */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Configuration Controls (Left 2 cols) */}
        <div className="lg:col-span-2 bg-sand-surface border border-sand-border rounded-lg p-5 sm:p-6 shadow-subtle space-y-6">
          <div className="flex items-center gap-2 pb-2 border-b border-sand-border">
            <Settings2 className="w-4 h-4 text-sand-accent" />
            <h3 className="text-sm font-semibold text-sand-text">
              Experiment Parameters
            </h3>
          </div>

          {/* 1. Notification Count */}
          <div>
            <div className="flex items-center justify-between mb-2">
              <label className="text-xs font-semibold text-sand-text">
                Notification Workload Volume (N)
              </label>
              <span className="text-xs font-bold text-sand-accent tabular-nums px-2 py-0.5 rounded bg-sand-surface-secondary border border-sand-border">
                {notificationCount.toLocaleString()} items
              </span>
            </div>
            <div className="grid grid-cols-2 sm:grid-cols-5 gap-2">
              {[10000, 50000, 100000, 500000, 1000000].map(count => (
                <button
                  key={count}
                  type="button"
                  onClick={() => setNotificationCount(count)}
                  className={`py-2 px-2 text-xs rounded-md border font-medium transition-colors ${
                    notificationCount === count
                      ? 'bg-sand-accent text-white dark:text-sand-text border-sand-accent'
                      : 'bg-sand-surface border-sand-border text-sand-text-secondary hover:text-sand-text hover:bg-sand-surface-secondary/40'
                  }`}
                >
                  {count >= 1000000 ? '1,000,000' : count.toLocaleString()}
                </button>
              ))}
            </div>
            <p className="mt-1.5 text-[11px] text-sand-text-secondary">
              Total synthetic notifications injected into the dispatcher queue during the trial.
            </p>
          </div>

          {/* 2. Scheduling Strategy */}
          <div>
            <label className="block text-xs font-semibold text-sand-text mb-2">
              Target Scheduling Strategy
            </label>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
              {[
                { id: 'fifo', label: 'FIFO Queue', desc: 'Linear queue O(1) / O(1)' },
                { id: 'sorted_list', label: 'Sorted List', desc: 'Sequential order O(n) / O(1)' },
                { id: 'binary_heap', label: 'Binary Heap', desc: 'Max-Heap O(log n) / O(log n)' }
              ].map(item => (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setStrategy(item.id as SchedulingStrategy)}
                  className={`p-3 rounded-lg border text-left transition-all ${
                    strategy === item.id
                      ? 'border-sand-accent bg-sand-accent-soft/30 ring-1 ring-sand-accent/30'
                      : 'border-sand-border bg-sand-surface hover:border-sand-border-strong hover:bg-sand-surface-secondary/20'
                  }`}
                >
                  <span className="text-xs font-semibold text-sand-text block">
                    {item.label}
                  </span>
                  <span className="text-[10px] text-sand-text-secondary font-mono">
                    {item.desc}
                  </span>
                </button>
              ))}
            </div>
          </div>

          {/* 3. Batch Size & 4. Worker Count */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-5 pt-2 border-t border-sand-border">
            {/* Batch size */}
            <div>
              <label className="block text-xs font-semibold text-sand-text mb-1.5">
                Ingestion Batch Size
              </label>
              <select
                value={batchSize}
                onChange={e => setBatchSize(Number(e.target.value))}
                className="w-full py-2 px-3 text-xs bg-sand-surface border border-sand-border rounded-md text-sand-text focus:outline-none focus:border-sand-border-strong tabular-nums"
              >
                <option value={1}>1 (Single element push)</option>
                <option value={100}>100 (Micro-batch)</option>
                <option value={500}>500 (Standard burst)</option>
                <option value={1000}>1,000 (Bulk ingest)</option>
              </select>
              <p className="mt-1 text-[11px] text-sand-text-secondary">
                Number of elements enqueued per dispatch iteration.
              </p>
            </div>

            {/* Worker Count Slider */}
            <div>
              <div className="flex items-center justify-between mb-1.5">
                <label className="text-xs font-semibold text-sand-text">
                  Concurrent Worker Threads (1–16)
                </label>
                <span className="text-xs font-bold text-sand-text tabular-nums px-2 py-0.5 rounded bg-sand-surface border border-sand-border">
                  {workerCount} threads
                </span>
              </div>
              <input
                type="range"
                min="1"
                max="16"
                step="1"
                value={workerCount}
                onChange={e => setWorkerCount(Number(e.target.value))}
                className="w-full accent-sand-accent cursor-pointer"
              />
              <p className="mt-1 text-[11px] text-sand-text-secondary">
                Simulated parallel dispatch consumer threads.
              </p>
            </div>
          </div>

          {/* Execution Action Button */}
          <div className="pt-4 border-t border-sand-border flex items-center justify-between">
            <div className="text-xs text-sand-text-secondary">
              Target: <strong className="text-sand-text">{strategy.toUpperCase()}</strong> with{' '}
              <strong className="text-sand-text">{notificationCount.toLocaleString()}</strong> items
            </div>

            <button
              type="button"
              onClick={() => setShowInfoBanner(true)}
              className="px-4 py-2 text-xs font-semibold rounded-md bg-sand-surface-secondary text-sand-text-secondary border border-sand-border hover:bg-sand-muted/30 transition-colors flex items-center gap-2 cursor-pointer"
              title="Execution requires Phase 2 backend engine"
            >
              <Play className="w-3.5 h-3.5 text-sand-accent" />
              Run Benchmark (Phase 2 Ingestion)
            </button>
          </div>
        </div>

        {/* Experiment Specifications & Overview (Right col) */}
        <div className="space-y-4">
          <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle space-y-4">
            <h3 className="text-xs font-semibold text-sand-text-secondary uppercase tracking-wider">
              DAA Evaluation Criteria
            </h3>

            <div className="space-y-2.5 text-xs text-sand-text leading-relaxed">
              <div className="p-3 rounded-md bg-sand-surface-secondary/40 border border-sand-border">
                <strong className="text-sand-accent block mb-0.5">Time Complexity:</strong>
                Empirical vs theoretical curve comparisons as N scales from 10k to 1M items.
              </div>

              <div className="p-3 rounded-md bg-sand-surface-secondary/40 border border-sand-border">
                <strong className="text-sand-accent block mb-0.5">Memory Footprint:</strong>
                Cache locality and node reference overhead of Binary Heap vs Linked List.
              </div>

              <div className="p-3 rounded-md bg-sand-surface-secondary/40 border border-sand-border">
                <strong className="text-sand-accent block mb-0.5">Dispatch Inversion:</strong>
                Frequency of high-priority tasks delayed behind lower-tier items.
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Future Result Metrics Placeholders & Layout */}
      <div className="bg-sand-surface border border-sand-border rounded-lg p-5 sm:p-6 shadow-subtle space-y-6">
        <div>
          <h3 className="text-sm font-semibold text-sand-text">
            Experimental Output Dashboard Layout
          </h3>
          <p className="text-xs text-sand-text-secondary">
            Structured placeholder areas ready for Phase 2 benchmark trial telemetry.
          </p>
        </div>

        {/* 6 Metric Placeholders */}
        <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-3">
          {[
            { label: 'Execution Time', unit: 'ms' },
            { label: 'Throughput', unit: 'ops/sec' },
            { label: 'Avg Waiting Time', unit: 'ms' },
            { label: 'Max Queue Depth', unit: 'items' },
            { label: 'Processed Count', unit: 'items' },
            { label: 'Failure Rate', unit: '%' }
          ].map(m => (
            <div
              key={m.label}
              className="p-3 rounded-lg border border-dashed border-sand-border bg-sand-surface-secondary/20 text-center"
            >
              <span className="text-[11px] text-sand-text-secondary block mb-1">
                {m.label}
              </span>
              <div className="font-mono text-base font-semibold text-sand-text-secondary/70">
                -- {m.unit}
              </div>
            </div>
          ))}
        </div>

        {/* Comparison Chart and Results Table Placeholder Area */}
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 pt-2">
          {/* Chart Placeholder */}
          <div className="border border-dashed border-sand-border rounded-lg p-8 flex flex-col items-center justify-center text-center bg-sand-surface-secondary/10 min-h-[220px]">
            <BarChart2 className="w-8 h-8 text-sand-text-secondary/60 mb-2" />
            <h4 className="text-xs font-semibold text-sand-text mb-1">
              Multi-Strategy Comparative Curves
            </h4>
            <p className="text-[11px] text-sand-text-secondary max-w-xs">
              Overlay of FIFO vs Sorted List vs Binary Heap throughput will populate after trials run.
            </p>
          </div>

          {/* Table Placeholder */}
          <div className="border border-dashed border-sand-border rounded-lg p-8 flex flex-col items-center justify-center text-center bg-sand-surface-secondary/10 min-h-[220px]">
            <TableIcon className="w-8 h-8 text-sand-text-secondary/60 mb-2" />
            <h4 className="text-xs font-semibold text-sand-text mb-1">
              Trial Breakdown Data Grid
            </h4>
            <p className="text-[11px] text-sand-text-secondary max-w-xs">
              Individual batch run timings, heap sift counts, and thread utilization logs.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
};
