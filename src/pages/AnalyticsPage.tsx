import React, { useEffect, useMemo, useState } from 'react';
import {
  BarChart3,
  Clock,
  Zap,
  Archive,
  CheckCircle2,
  FileText,
  Layers,
} from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  Cell,
  PieChart,
  Pie,
  Legend,
} from 'recharts';
import { useNotifications } from '../state/NotificationProvider';
import { useTheme } from '../state/ThemeProvider';
import { api } from '../services/api';
import { LogCompressionReport, ProcessingLogEntry } from '../types/notification';
import { KpiCard } from '../components/cards/KpiCard';
import { getPlatformMeta } from '../utils/platformMeta';
import { getStatusDisplayName } from '../utils/formatters';

export const AnalyticsPage: React.FC = () => {
  const { notifications, metrics, refreshAll } = useNotifications();
  const { theme } = useTheme();
  const [logs, setLogs] = useState<ProcessingLogEntry[]>([]);
  const [compression, setCompression] = useState<LogCompressionReport | null>(null);
  const [compressing, setCompressing] = useState(false);

  useEffect(() => {
    api.getLogs().then(setLogs).catch(() => {});
  }, [metrics?.storedLogCount, metrics?.totalProcessed, notifications.length]);

  const platformData = useMemo(() => {
    const counts: Record<string, number> = {};
    for (const n of notifications) {
      counts[n.platform] = (counts[n.platform] || 0) + 1;
    }
    return Object.entries(counts).map(([platform, count]) => {
      const meta = getPlatformMeta(platform);
      return {
        name: meta.label,
        count,
        color: meta.accentHex,
      };
    });
  }, [notifications]);

  const statusData = useMemo(() => {
    const counts: Record<string, number> = {};
    for (const n of notifications) {
      counts[n.status] = (counts[n.status] || 0) + 1;
    }
    const palette: Record<string, string> = {
      SENT: '#10B981',
      PRIORITIZED: '#C38D46',
      QUEUED: '#3B82F6',
      FAILED: '#EF4444',
      RECEIVED: '#78716C',
      PROCESSING: '#6366F1',
    };
    return Object.entries(counts).map(([rawStatus, value]) => ({
      name: getStatusDisplayName(rawStatus),
      value,
      color: palette[rawStatus] || '#98724F',
    }));
  }, [notifications]);

  const handleCompressLogs = async () => {
    setCompressing(true);
    try {
      const report = await api.compressLogs();
      setCompression(report);
      await refreshAll();
    } finally {
      setCompressing(false);
    }
  };

  const gridStroke = theme === 'dark' ? '#3B322A' : '#E5DCD0';
  const axisColor = theme === 'dark' ? '#C1B4A5' : '#74695E';

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <KpiCard
          label="Processed Total"
          value={metrics?.totalProcessed ?? 0}
          description={`${metrics?.sentCount ?? 0} delivered · ${metrics?.failedCount ?? 0} failed`}
          icon={CheckCircle2}
        />
        <KpiCard
          label="Live Throughput"
          value={`${Math.round(metrics?.throughputPerSec ?? 0)} /s`}
          description="Measured worker delivery rate"
          icon={Zap}
        />
        <KpiCard
          label="Avg Queue Wait"
          value={`${(metrics?.avgQueueWaitMs ?? 0).toFixed(2)} ms`}
          description={`Processing: ${(metrics?.avgProcessingTimeMs ?? 0).toFixed(2)} ms`}
          icon={Clock}
        />
        <KpiCard
          label="Huffman Log Ratio"
          value={`${(metrics?.lastCompressionRatio ?? 1).toFixed(2)}x`}
          description={`${metrics?.storedLogCount ?? 0} stored log entries`}
          icon={Archive}
        />
      </div>

      {/* Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="bg-sand-surface border border-sand-border rounded-xl p-5 shadow-subtle">
          <div className="flex items-center gap-2 mb-4">
            <BarChart3 className="w-4 h-4 text-sand-accent" />
            <h3 className="text-sm font-bold text-sand-text">
              Volume by Platform
            </h3>
          </div>
          <div className="h-64">
            {platformData.length === 0 ? (
              <div className="h-full flex items-center justify-center text-xs text-sand-text-secondary">
                Send messages from the Friend Portal to view live platform distribution.
              </div>
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={platformData}>
                  <CartesianGrid strokeDasharray="3 3" stroke={gridStroke} />
                  <XAxis dataKey="name" tick={{ fill: axisColor, fontSize: 11 }} />
                  <YAxis allowDecimals={false} tick={{ fill: axisColor, fontSize: 11 }} />
                  <Tooltip />
                  <Bar dataKey="count" radius={[6, 6, 0, 0]} maxBarSize={64}>
                    {platformData.map(entry => (
                      <Cell key={entry.name} fill={entry.color} />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            )}
          </div>
        </div>

        <div className="bg-sand-surface border border-sand-border rounded-xl p-5 shadow-subtle">
          <div className="flex items-center gap-2 mb-4">
            <Layers className="w-4 h-4 text-sand-accent" />
            <h3 className="text-sm font-bold text-sand-text">
              Pipeline Lifecycle Status
            </h3>
          </div>
          <div className="h-64">
            {statusData.length === 0 ? (
              <div className="h-full flex items-center justify-center text-xs text-sand-text-secondary">
                No notifications processed yet.
              </div>
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie
                    data={statusData}
                    dataKey="value"
                    nameKey="name"
                    cx="50%"
                    cy="48%"
                    innerRadius={52}
                    outerRadius={80}
                    paddingAngle={3}
                  >
                    {statusData.map(entry => (
                      <Cell key={entry.name} fill={entry.color} />
                    ))}
                  </Pie>
                  <Tooltip />
                  <Legend verticalAlign="bottom" height={30} wrapperStyle={{ fontSize: '12px' }} />
                </PieChart>
              </ResponsiveContainer>
            )}
          </div>
        </div>
      </div>

      {/* Stage 13 Huffman Compression Panel */}
      <div className="bg-sand-surface border border-sand-border rounded-xl p-5 shadow-subtle space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <h3 className="text-sm font-bold text-sand-text">
              Stage 13: Greedy Huffman Log Compression
            </h3>
            <p className="text-xs text-sand-text-secondary">
              Compresses stored delivery logs with prefix-free Huffman coding and verifies lossless round-trip decoding.
            </p>
          </div>
          <button
            onClick={handleCompressLogs}
            disabled={compressing || logs.length === 0}
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-semibold bg-sand-accent text-white hover:opacity-90 disabled:opacity-50"
          >
            <Archive className="w-3.5 h-3.5" />
            {compressing ? 'Compressing...' : 'Run Huffman Compression'}
          </button>
        </div>

        {compression && (
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
            <div className="p-3 rounded-lg bg-sand-surface-secondary border border-sand-border">
              <span className="text-sand-text-secondary block">Original Size</span>
              <span className="font-bold text-sand-text">{compression.originalBytes} B</span>
            </div>
            <div className="p-3 rounded-lg bg-sand-surface-secondary border border-sand-border">
              <span className="text-sand-text-secondary block">Compressed Payload</span>
              <span className="font-bold text-sand-text">
                {compression.compressedDataBytes} B (Total {compression.totalCompressedBytes} B)
              </span>
            </div>
            <div className="p-3 rounded-lg bg-sand-surface-secondary border border-sand-border">
              <span className="text-sand-text-secondary block">Space Savings</span>
              <span className="font-bold text-emerald-700 dark:text-emerald-300">
                {compression.spaceSavingsPercent.toFixed(1)}% ({compression.totalCompressionRatio.toFixed(2)}x)
              </span>
            </div>
            <div className="p-3 rounded-lg bg-sand-surface-secondary border border-sand-border">
              <span className="text-sand-text-secondary block">Lossless Check</span>
              <span className="font-bold text-sand-text">
                {compression.roundtripVerified ? 'Verified OK' : 'Mismatch'}
              </span>
            </div>
          </div>
        )}

        <div className="space-y-2">
          <div className="flex items-center gap-1.5 text-xs font-semibold text-sand-text-secondary">
            <FileText className="w-3.5 h-3.5" />
            Recent Delivery Logs ({logs.length})
          </div>
          {logs.length === 0 ? (
            <p className="text-xs text-sand-text-secondary">
              Logs populate automatically as incoming messages are processed.
            </p>
          ) : (
            <div className="max-h-56 overflow-y-auto divide-y divide-sand-border border border-sand-border rounded-lg text-xs">
              {logs.slice(0, 20).map(l => (
                <div key={l.id} className="p-2.5 flex items-center justify-between gap-3">
                  <div className="min-w-0 flex items-center gap-2">
                    <span className="font-mono text-sand-text-secondary">#{l.notificationId}</span>
                    <span className="font-semibold text-sand-text uppercase">
                      [{l.platform}]
                    </span>
                    <span className="text-sand-text-secondary">
                      Attempts: {l.attempts} · Wait: {l.queueWaitMs.toFixed(2)}ms
                    </span>
                  </div>
                  <div className="flex items-center gap-3 flex-shrink-0 font-mono text-[11px] text-sand-text-secondary">
                    <span className="text-emerald-700 dark:text-emerald-300 font-semibold">
                      {l.status}
                    </span>
                    <span>{l.processingTimeMs.toFixed(1)}ms</span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
