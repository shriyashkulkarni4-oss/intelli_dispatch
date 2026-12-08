import React, { useState } from 'react';
import { FlaskConical, Play, Clock, Zap } from 'lucide-react';
import { api } from '../services/api';
import { BenchmarkResponse } from '../types/notification';

const BENCHMARK_MODULES = [
  { id: 'QUEUE', label: 'Unit I: Queue Operations (Insert + Drain)' },
  { id: 'PIPELINE_BATCH', label: 'Stage 11: Concurrent Batch + Worker Pool' },
  { id: 'BULK_SORT', label: 'Unit II: MergeSort vs Heap Inserts vs BuildHeap' },
  { id: 'INVERSION_COUNT', label: 'Unit II: Priority Inversion Counting (O(n log n))' },
  { id: 'TOP_K', label: 'Unit II: Quickselect Top-K vs Heap Top-K' },
  { id: 'EDF', label: 'Unit IV: Earliest Deadline First (Greedy)' },
  { id: 'SLOT_COLORING', label: 'Unit IV: Conflict-Free Slot Backtracking' },
  { id: 'KNAPSACK', label: 'Unit III: 0/1 Knapsack DP vs Greedy Ratio' },
  { id: 'WORKER_FLOW', label: 'Unit V: Ford-Fulkerson Max-Flow Assignment' },
  { id: 'HUFFMAN', label: 'Unit IV: Huffman Log Compression' },
];

export const BenchmarkLabPage: React.FC = () => {
  const [moduleName, setModuleName] = useState('QUEUE');
  const [strategy, setStrategy] = useState('CUSTOM_BINARY_HEAP');
  const [workload, setWorkload] = useState('RANDOM');
  const [n, setN] = useState(50000);
  const [batchSize, setBatchSize] = useState(500);
  const [workers, setWorkers] = useState(4);
  const [timeoutMs, setTimeoutMs] = useState(3000);
  const [running, setRunning] = useState(false);
  const [results, setResults] = useState<BenchmarkResponse[]>([]);
  const [error, setError] = useState<string | null>(null);

  const handleRun = async () => {
    setRunning(true);
    setError(null);
    try {
      const res = await api.runBenchmark({
        module: moduleName,
        strategy,
        workload,
        n,
        batchSize,
        workers,
        warmupRuns: 1,
        measuredRuns: 3,
        timeoutMs,
      });
      setResults(prev => [res, ...prev]);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Benchmark failed');
    } finally {
      setRunning(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="bg-sand-surface border border-sand-border rounded-xl p-5 shadow-subtle space-y-5">
        <div className="flex items-center justify-between flex-wrap gap-3">
          <div className="flex items-center gap-2">
            <FlaskConical className="w-4 h-4 text-sand-accent" />
            <h3 className="text-sm font-bold text-sand-text">
              Live Java DAA Benchmark Runner (Warm-up + 3 Measured Runs)
            </h3>
          </div>
          <button
            onClick={handleRun}
            disabled={running}
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-semibold bg-sand-accent text-white hover:opacity-90 disabled:opacity-50"
          >
            <Play className="w-3.5 h-3.5" />
            {running ? 'Running on JVM...' : 'Run Live Benchmark'}
          </button>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 text-xs">
          <div>
            <label className="block font-semibold text-sand-text mb-1">DAA Module</label>
            <select
              value={moduleName}
              onChange={e => setModuleName(e.target.value)}
              className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
            >
              {BENCHMARK_MODULES.map(m => (
                <option key={m.id} value={m.id}>
                  {m.label}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block font-semibold text-sand-text mb-1">Strategy</label>
            <select
              value={strategy}
              onChange={e => setStrategy(e.target.value)}
              className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
            >
              <option value="CUSTOM_BINARY_HEAP">CUSTOM_BINARY_HEAP</option>
              <option value="HEAP_PRIORITY_QUEUE">HEAP_PRIORITY_QUEUE</option>
              <option value="SORTED_LIST">SORTED_LIST</option>
              <option value="FIFO">FIFO</option>
              <option value="MERGE_SORT">MERGE_SORT</option>
              <option value="QUICKSELECT">QUICKSELECT</option>
            </select>
          </div>

          <div>
            <label className="block font-semibold text-sand-text mb-1">Workload Case</label>
            <select
              value={workload}
              onChange={e => setWorkload(e.target.value)}
              className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
            >
              <option value="RANDOM">RANDOM (Average Case)</option>
              <option value="ASCENDING">ASCENDING (Best/Worst Edge)</option>
              <option value="DESCENDING">DESCENDING (Adversarial)</option>
              <option value="CLUSTERED">CLUSTERED (Tie Heavy)</option>
            </select>
          </div>

          <div>
            <label className="block font-semibold text-sand-text mb-1">Input Size (N)</label>
            <select
              value={n}
              onChange={e => setN(Number(e.target.value))}
              className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
            >
              <option value={25}>25 (Slot Coloring small)</option>
              <option value={500}>500 (Knapsack / Slot)</option>
              <option value={10000}>10,000</option>
              <option value={50000}>50,000</option>
              <option value={100000}>100,000</option>
              <option value={500000}>500,000</option>
            </select>
          </div>

          <div>
            <label className="block font-semibold text-sand-text mb-1">Batch Size / Workers</label>
            <div className="grid grid-cols-2 gap-2">
              <input
                type="number"
                value={batchSize}
                onChange={e => setBatchSize(Number(e.target.value))}
                className="px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
                title="Batch Size"
              />
              <input
                type="number"
                value={workers}
                onChange={e => setWorkers(Number(e.target.value))}
                className="px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
                title="Workers"
              />
            </div>
          </div>

          <div>
            <label className="block font-semibold text-sand-text mb-1">Timeout Guard (ms)</label>
            <input
              type="number"
              value={timeoutMs}
              onChange={e => setTimeoutMs(Number(e.target.value))}
              className="w-full px-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-sand-text"
            />
          </div>
        </div>

        {error && <p className="text-xs text-rose-600 dark:text-rose-400">{error}</p>}
      </div>

      {/* Results Table */}
      <div className="bg-sand-surface border border-sand-border rounded-xl shadow-subtle overflow-hidden">
        <div className="px-5 py-3.5 border-b border-sand-border flex items-center justify-between">
          <h3 className="text-sm font-bold text-sand-text">
            Measured Benchmark Results ({results.length})
          </h3>
          <span className="text-[11px] text-sand-text-secondary">
            Zero I/O — executes pure Java DAA modules in-memory
          </span>
        </div>

        {results.length === 0 ? (
          <div className="p-8 text-center text-xs text-sand-text-secondary">
            Click <strong>Run Live Benchmark</strong> above to measure real execution time &amp; throughput.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-sand-surface-secondary/70 border-b border-sand-border text-sand-text-secondary">
                  <th className="py-2.5 px-4">Module</th>
                  <th className="py-2.5 px-4">Strategy / Workload</th>
                  <th className="py-2.5 px-4">N</th>
                  <th className="py-2.5 px-4">Status</th>
                  <th className="py-2.5 px-4">Mean Time</th>
                  <th className="py-2.5 px-4">Throughput</th>
                  <th className="py-2.5 px-4">Extra Metrics</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-sand-border">
                {results.map((r, i) => (
                  <tr key={i} className="hover:bg-sand-surface-secondary/40">
                    <td className="py-2.5 px-4 font-semibold text-sand-text">{r.module}</td>
                    <td className="py-2.5 px-4 text-sand-text-secondary">
                      {r.strategy} · {r.workload}
                    </td>
                    <td className="py-2.5 px-4 font-mono">{r.n.toLocaleString()}</td>
                    <td className="py-2.5 px-4">
                      <span
                        className={`px-2 py-0.5 rounded font-semibold text-[11px] ${
                          r.status === 'ok'
                            ? 'bg-emerald-500/15 text-emerald-800 dark:text-emerald-300'
                            : 'bg-rose-500/15 text-rose-800 dark:text-rose-300'
                        }`}
                      >
                        {r.status}
                      </span>
                    </td>
                    <td className="py-2.5 px-4 font-mono">
                      <span className="inline-flex items-center gap-1">
                        <Clock className="w-3 h-3 text-sand-accent" />
                        {r.meanTimeMs.toFixed(3)} ± {r.stdevTimeMs.toFixed(3)} ms
                      </span>
                    </td>
                    <td className="py-2.5 px-4 font-mono">
                      <span className="inline-flex items-center gap-1">
                        <Zap className="w-3 h-3 text-sand-accent" />
                        {Math.round(r.meanThroughputPerSec).toLocaleString()} /s
                      </span>
                    </td>
                    <td className="py-2.5 px-4 font-mono text-[11px] text-sand-text-secondary">
                      {JSON.stringify(r.extraMetrics)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};
