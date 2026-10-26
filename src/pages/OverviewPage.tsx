import React, { useState, useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Bell,
  Clock,
  CheckCircle2,
  XCircle,
  BarChart,
  Zap,
  ArrowRight,
  Info,
  Eye,
  Layers
} from 'lucide-react';
import {
  ResponsiveContainer,
  AreaChart,
  Area,
  XAxis,
  YAxis,
  Tooltip,
  PieChart,
  Pie,
  Cell,
  BarChart as RechartsBarChart,
  Bar,
  CartesianGrid
} from 'recharts';
import { useNotifications } from '../state/NotificationProvider';
import { useTheme } from '../state/ThemeProvider';
import { KpiCard } from '../components/cards/KpiCard';
import { StatusBadge } from '../components/feedback/StatusBadge';
import { PriorityBadge } from '../components/cards/PriorityBadge';
import { NotificationDetailModal } from '../components/dialogs/NotificationDetailModal';
import { NotificationItem, NotificationStatus } from '../types/notification';
import { formatRelativeTime } from '../utils/formatters';

export const OverviewPage: React.FC = () => {
  const navigate = useNavigate();
  const { notifications, stats, updateStatus } = useNotifications();
  const { theme } = useTheme();

  const [selectedNotification, setSelectedNotification] = useState<NotificationItem | null>(null);

  // Recent 6 notifications
  const recentNotifications = useMemo(() => {
    return [...notifications].slice(0, 6);
  }, [notifications]);

  // Chart data: Volume over past intervals (simulated buckets from dataset)
  const volumeData = useMemo(() => {
    const buckets = [
      { time: '08:00', count: 4 },
      { time: '10:00', count: 7 },
      { time: '12:00', count: 12 },
      { time: '14:00', count: 18 },
      { time: '16:00', count: 15 },
      { time: '18:00', count: 22 },
      { time: '20:00', count: notifications.length }
    ];
    return buckets;
  }, [notifications.length]);

  // Chart data: Status distribution
  const statusPieData = useMemo(() => {
    return [
      { name: 'Processed', value: stats.processed, color: '#47775C' },
      { name: 'Pending', value: stats.pending, color: '#946A2D' },
      { name: 'Processing', value: stats.processing, color: '#526C83' },
      { name: 'Failed', value: stats.failed, color: '#A84D46' },
    ];
  }, [stats]);

  // Chart data: Priority distribution tiers
  const priorityTierData = useMemo(() => {
    let low = 0, medium = 0, high = 0, critical = 0;
    notifications.forEach(n => {
      if (n.priorityScore >= 90) critical++;
      else if (n.priorityScore >= 70) high++;
      else if (n.priorityScore >= 40) medium++;
      else low++;
    });

    return [
      { tier: 'Low (0-39)', count: low, fill: '#74695E' },
      { tier: 'Medium (40-69)', count: medium, fill: '#526C83' },
      { tier: 'High (70-89)', count: high, fill: '#946A2D' },
      { tier: 'Critical (90+)', count: critical, fill: '#A84D46' },
    ];
  }, [notifications]);

  const gridColor = theme === 'dark' ? '#393129' : '#E5DCD0';
  const textColor = theme === 'dark' ? '#C1B4A5' : '#74695E';
  const tooltipBg = theme === 'dark' ? '#2D2722' : '#FFFCF7';
  const tooltipBorder = theme === 'dark' ? '#4A4037' : '#C7B59D';

  return (
    <div className="space-y-6">
      {/* Header section */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-2 border-b border-sand-border">
        <div>
          <div className="flex items-center gap-2">
            <h2 className="text-xl sm:text-2xl font-bold text-sand-text">
              Overview
            </h2>
            <span className="text-[11px] font-medium px-2 py-0.5 rounded-full bg-sand-surface-secondary text-sand-text-secondary border border-sand-border">
              Simulated Operations
            </span>
          </div>
          <p className="text-xs sm:text-sm text-sand-text-secondary mt-1">
            Monitor notification activity, priority distribution, and dispatch status.
          </p>
        </div>

        <button
          onClick={() => navigate('/submit')}
          className="inline-flex items-center justify-center gap-2 px-3.5 py-2 text-xs font-medium rounded-md bg-sand-accent text-white dark:text-sand-text hover:bg-sand-accent-hover transition-colors shadow-sm self-start sm:self-auto"
        >
          Submit Notification
          <ArrowRight className="w-3.5 h-3.5" />
        </button>
      </div>

      {/* KPI Cards Grid */}
      <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-3 sm:gap-4">
        <KpiCard
          label="Total"
          value={stats.total}
          description="All recorded items"
          icon={Bell}
        />
        <KpiCard
          label="Pending"
          value={stats.pending}
          description="Queued for dispatch"
          icon={Clock}
          variant="warning"
        />
        <KpiCard
          label="Processing"
          value={stats.processing}
          description="In active buffer"
          icon={Layers}
          variant="info"
        />
        <KpiCard
          label="Processed"
          value={stats.processed}
          description="Successfully sent"
          icon={CheckCircle2}
          variant="success"
        />
        <KpiCard
          label="Failed"
          value={stats.failed}
          description="Delivery errors"
          icon={XCircle}
          variant="danger"
        />
        <KpiCard
          label="Avg Priority"
          value={stats.avgPriority}
          description="Score mean (0-100)"
          icon={BarChart}
        />
      </div>

      {/* Analytical Charts Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* A. Volume Over Time */}
        <div className="lg:col-span-2 bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle flex flex-col justify-between">
          <div className="flex items-center justify-between mb-4">
            <div>
              <h3 className="text-sm font-semibold text-sand-text">
                Notification Volume Over Time
              </h3>
              <p className="text-xs text-sand-text-secondary">
                Cumulative notifications logged throughout the day
              </p>
            </div>
            <span className="text-[11px] text-sand-text-secondary px-2 py-0.5 bg-sand-surface-secondary rounded border border-sand-border">
              Illustrative 24h Window
            </span>
          </div>

          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={volumeData} margin={{ top: 10, right: 10, left: -20, bottom: 0 }}>
                <defs>
                  <linearGradient id="sandVolumeGrad" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor={theme === 'dark' ? '#C3A17D' : '#98724F'} stopOpacity={0.4} />
                    <stop offset="95%" stopColor={theme === 'dark' ? '#C3A17D' : '#98724F'} stopOpacity={0.0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke={gridColor} vertical={false} />
                <XAxis dataKey="time" stroke={textColor} fontSize={11} tickLine={false} />
                <YAxis stroke={textColor} fontSize={11} tickLine={false} />
                <Tooltip
                  contentStyle={{
                    backgroundColor: tooltipBg,
                    borderColor: tooltipBorder,
                    borderRadius: '8px',
                    fontSize: '12px',
                    color: textColor
                  }}
                  formatter={(val: any) => [`${val} notifications`, 'Volume']}
                />
                <Area
                  type="monotone"
                  dataKey="count"
                  stroke={theme === 'dark' ? '#C3A17D' : '#98724F'}
                  strokeWidth={2}
                  fillOpacity={1}
                  fill="url(#sandVolumeGrad)"
                />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* B. Notification Status Distribution */}
        <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle flex flex-col justify-between">
          <div className="mb-2">
            <h3 className="text-sm font-semibold text-sand-text">
              Status Distribution
            </h3>
            <p className="text-xs text-sand-text-secondary">
              Breakdown across execution phases
            </p>
          </div>

          <div className="h-52 w-full flex items-center justify-center">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={statusPieData}
                  cx="50%"
                  cy="50%"
                  innerRadius={50}
                  outerRadius={75}
                  paddingAngle={3}
                  dataKey="value"
                >
                  {statusPieData.map((entry, index) => (
                    <Cell key={`cell-${index}`} fill={entry.color} />
                  ))}
                </Pie>
                <Tooltip
                  contentStyle={{
                    backgroundColor: tooltipBg,
                    borderColor: tooltipBorder,
                    borderRadius: '8px',
                    fontSize: '12px'
                  }}
                />
              </PieChart>
            </ResponsiveContainer>
          </div>

          {/* Custom Legend */}
          <div className="grid grid-cols-2 gap-2 pt-2 border-t border-sand-border text-xs">
            {statusPieData.map(item => (
              <div key={item.name} className="flex items-center gap-1.5">
                <span className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: item.color }} />
                <span className="text-sand-text-secondary">{item.name}:</span>
                <span className="font-semibold text-sand-text tabular-nums">{item.value}</span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Priority Distribution and Queue Summary Row */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* C. Priority Distribution */}
        <div className="lg:col-span-2 bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle">
          <div className="flex items-center justify-between mb-4">
            <div>
              <h3 className="text-sm font-semibold text-sand-text">
                Priority Distribution Tiers
              </h3>
              <p className="text-xs text-sand-text-secondary">
                Simulated priority scores clustered into operational urgency tiers
              </p>
            </div>
            <span className="text-[11px] text-sand-text-secondary flex items-center gap-1">
              <Info className="w-3.5 h-3.5" /> Deterministic Formula
            </span>
          </div>

          <div className="h-56 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <RechartsBarChart data={priorityTierData} margin={{ top: 10, right: 10, left: -20, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke={gridColor} vertical={false} />
                <XAxis dataKey="tier" stroke={textColor} fontSize={11} tickLine={false} />
                <YAxis stroke={textColor} fontSize={11} tickLine={false} allowDecimals={false} />
                <Tooltip
                  contentStyle={{
                    backgroundColor: tooltipBg,
                    borderColor: tooltipBorder,
                    borderRadius: '8px',
                    fontSize: '12px'
                  }}
                  formatter={(val: any) => [`${val} notifications`, 'Count']}
                />
                <Bar dataKey="count" radius={[4, 4, 0, 0]}>
                  {priorityTierData.map((entry, index) => (
                    <Cell key={`tier-${index}`} fill={entry.fill} />
                  ))}
                </Bar>
              </RechartsBarChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Queue Health & Dispatch Throughput Summary */}
        <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle flex flex-col justify-between">
          <div>
            <div className="flex items-center justify-between mb-3">
              <h3 className="text-sm font-semibold text-sand-text">
                Queue Health Summary
              </h3>
              <span className="text-[11px] font-medium px-2 py-0.5 rounded bg-status-success-bg text-status-success-text border border-current/20">
                Nominal
              </span>
            </div>

            <p className="text-xs text-sand-text-secondary mb-4 leading-relaxed">
              Real-time snapshot derived from the shared client dataset. Dispatch workers will process pending queues when Phase 2 is connected.
            </p>

            <div className="space-y-2.5">
              <div className="flex items-center justify-between p-2 rounded bg-sand-surface-secondary/40 border border-sand-border text-xs">
                <span className="text-sand-text-secondary">Awaiting Dispatch</span>
                <span className="font-semibold text-sand-text tabular-nums">{stats.pending} items</span>
              </div>
              <div className="flex items-center justify-between p-2 rounded bg-sand-surface-secondary/40 border border-sand-border text-xs">
                <span className="text-sand-text-secondary">In Processing Buffer</span>
                <span className="font-semibold text-sand-text tabular-nums">{stats.processing} items</span>
              </div>
              <div className="flex items-center justify-between p-2 rounded bg-sand-surface-secondary/40 border border-sand-border text-xs">
                <span className="text-sand-text-secondary">Successfully Completed</span>
                <span className="font-semibold text-sand-text tabular-nums">{stats.processed} items</span>
              </div>
              <div className="flex items-center justify-between p-2 rounded bg-sand-surface-secondary/40 border border-sand-border text-xs">
                <span className="text-sand-text-secondary">Dispatch Failures</span>
                <span className="font-semibold text-sand-text tabular-nums text-status-failed-text">{stats.failed} items</span>
              </div>
            </div>
          </div>

          <div className="mt-4 pt-3 border-t border-sand-border flex items-center justify-between text-xs">
            <span className="text-sand-text-secondary flex items-center gap-1.5">
              <Zap className="w-3.5 h-3.5 text-sand-accent" />
              Throughput
            </span>
            <span className="font-medium text-sand-text tabular-nums">
              {stats.simulatedThroughput}
            </span>
          </div>
        </div>
      </div>

      {/* Recent Notifications Table */}
      <div className="bg-sand-surface border border-sand-border rounded-lg shadow-subtle overflow-hidden">
        <div className="p-4 sm:p-5 border-b border-sand-border flex items-center justify-between">
          <div>
            <h3 className="text-sm font-semibold text-sand-text">
              Recent Notifications
            </h3>
            <p className="text-xs text-sand-text-secondary">
              Latest items received by the dispatch monitoring engine
            </p>
          </div>
          <button
            onClick={() => navigate('/notifications')}
            className="text-xs font-medium text-sand-accent hover:text-sand-accent-hover inline-flex items-center gap-1 transition-colors"
          >
            View all
            <ArrowRight className="w-3.5 h-3.5" />
          </button>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse text-xs">
            <thead>
              <tr className="border-b border-sand-border bg-sand-surface-secondary/40 text-sand-text-secondary uppercase text-[11px] tracking-wider">
                <th className="py-2.5 px-4 font-semibold">ID</th>
                <th className="py-2.5 px-4 font-semibold">Source</th>
                <th className="py-2.5 px-4 font-semibold">Message Preview</th>
                <th className="py-2.5 px-4 font-semibold">Category</th>
                <th className="py-2.5 px-4 font-semibold">Priority</th>
                <th className="py-2.5 px-4 font-semibold">Status</th>
                <th className="py-2.5 px-4 font-semibold">Time</th>
                <th className="py-2.5 px-4 font-semibold text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-sand-border">
              {recentNotifications.map(item => (
                <tr
                  key={item.id}
                  onClick={() => setSelectedNotification(item)}
                  className="hover:bg-sand-surface-secondary/30 cursor-pointer transition-colors"
                >
                  <td className="py-3 px-4 font-mono font-medium text-sand-text">
                    {item.id}
                  </td>
                  <td className="py-3 px-4 font-medium text-sand-text">
                    {item.source}
                  </td>
                  <td className="py-3 px-4 max-w-xs truncate text-sand-text-secondary" title={item.message}>
                    {item.message}
                  </td>
                  <td className="py-3 px-4 text-sand-text-secondary">
                    {item.category}
                  </td>
                  <td className="py-3 px-4">
                    <PriorityBadge score={item.priorityScore} showTier={false} />
                  </td>
                  <td className="py-3 px-4">
                    <StatusBadge status={item.status} size="sm" />
                  </td>
                  <td className="py-3 px-4 text-sand-text-secondary tabular-nums whitespace-nowrap">
                    {formatRelativeTime(item.createdAt)}
                  </td>
                  <td className="py-3 px-4 text-right">
                    <button
                      onClick={(e) => {
                        e.stopPropagation();
                        setSelectedNotification(item);
                      }}
                      className="p-1 rounded text-sand-text-secondary hover:text-sand-text hover:bg-sand-muted/40 transition-colors"
                      title="Inspect Notification Details"
                    >
                      <Eye className="w-4 h-4" />
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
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
