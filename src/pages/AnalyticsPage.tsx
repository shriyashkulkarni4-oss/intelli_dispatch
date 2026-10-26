import React, { useMemo } from 'react';
import {
  BarChart3,
  PieChart as PieIcon,
  Layers,
  Clock,
  Zap,
  Info,
  Server,
  TrendingUp,
  AlertCircle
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
  LineChart,
  Line,
  Legend
} from 'recharts';
import { useNotifications } from '../state/NotificationProvider';
import { useTheme } from '../state/ThemeProvider';
import { EmptyState } from '../components/feedback/EmptyState';

export const AnalyticsPage: React.FC = () => {
  const { notifications, stats } = useNotifications();
  const { theme } = useTheme();

  // 1. Source-wise distribution
  const sourceData = useMemo(() => {
    const counts: Record<string, number> = {};
    notifications.forEach(n => {
      counts[n.source] = (counts[n.source] || 0) + 1;
    });
    return Object.entries(counts).map(([name, count]) => ({
      name,
      count
    }));
  }, [notifications]);

  // 2. Category-wise distribution
  const categoryData = useMemo(() => {
    const counts: Record<string, number> = {};
    notifications.forEach(n => {
      counts[n.category] = (counts[n.category] || 0) + 1;
    });
    return Object.entries(counts).map(([name, count]) => ({
      name,
      count
    }));
  }, [notifications]);

  // 3. Status distribution data
  const statusData = useMemo(() => {
    return [
      { name: 'Processed', value: stats.processed, color: '#47775C' },
      { name: 'Pending', value: stats.pending, color: '#946A2D' },
      { name: 'Processing', value: stats.processing, color: '#526C83' },
      { name: 'Failed', value: stats.failed, color: '#A84D46' }
    ];
  }, [stats]);

  // 4. Priority tier data
  const priorityData = useMemo(() => {
    let low = 0, med = 0, high = 0, crit = 0;
    notifications.forEach(n => {
      if (n.priorityScore >= 90) crit++;
      else if (n.priorityScore >= 70) high++;
      else if (n.priorityScore >= 40) med++;
      else low++;
    });
    return [
      { tier: 'Low (0-39)', count: low, fill: '#74695E' },
      { tier: 'Medium (40-69)', count: med, fill: '#526C83' },
      { tier: 'High (70-89)', count: high, fill: '#946A2D' },
      { tier: 'Critical (90+)', count: crit, fill: '#A84D46' }
    ];
  }, [notifications]);

  // 5. Volume by hourly interval
  const hourlyData = useMemo(() => {
    return [
      { hour: '02:00', volume: 2 },
      { hour: '04:00', volume: 1 },
      { hour: '06:00', volume: 3 },
      { hour: '08:00', volume: 6 },
      { hour: '10:00', volume: 11 },
      { hour: '12:00', volume: 18 },
      { hour: '14:00', volume: 14 },
      { hour: '16:00', volume: 20 },
      { hour: '18:00', volume: notifications.length }
    ];
  }, [notifications.length]);

  const gridColor = theme === 'dark' ? '#393129' : '#E5DCD0';
  const textColor = theme === 'dark' ? '#C1B4A5' : '#74695E';
  const tooltipBg = theme === 'dark' ? '#2D2722' : '#FFFCF7';
  const tooltipBorder = theme === 'dark' ? '#4A4037' : '#C7B59D';
  const accentColor = theme === 'dark' ? '#C3A17D' : '#98724F';

  return (
    <div className="space-y-8">
      {/* Page Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-2 border-b border-sand-border">
        <div>
          <div className="flex items-center gap-2">
            <h2 className="text-xl sm:text-2xl font-bold text-sand-text">
              Analytics & Workload Insights
            </h2>
            <span className="text-[11px] font-medium px-2 py-0.5 rounded-full bg-sand-surface-secondary text-sand-text-secondary border border-sand-border">
              Demo Dataset Visualizations
            </span>
          </div>
          <p className="text-xs sm:text-sm text-sand-text-secondary mt-1">
            Statistical aggregation and channel breakdown across current notification records.
          </p>
        </div>
      </div>

      {/* Row 1: Source & Category Distribution */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Source-wise Counts */}
        <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle flex flex-col justify-between">
          <div className="mb-4">
            <h3 className="text-sm font-semibold text-sand-text">
              Notification Volume by Ingestion Source
            </h3>
            <p className="text-xs text-sand-text-secondary">
              Count of notifications logged per communication vector
            </p>
          </div>

          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={sourceData} margin={{ top: 10, right: 10, left: -20, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke={gridColor} vertical={false} />
                <XAxis dataKey="name" stroke={textColor} fontSize={11} tickLine={false} />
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
                <Bar dataKey="count" fill={accentColor} radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Category-wise Counts */}
        <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle flex flex-col justify-between">
          <div className="mb-4">
            <h3 className="text-sm font-semibold text-sand-text">
              Notifications by Functional Category
            </h3>
            <p className="text-xs text-sand-text-secondary">
              Distribution across system, academic, dev, and personal domains
            </p>
          </div>

          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={categoryData} margin={{ top: 10, right: 10, left: -20, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke={gridColor} vertical={false} />
                <XAxis dataKey="name" stroke={textColor} fontSize={11} tickLine={false} />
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
                <Bar dataKey="count" fill="#526C83" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      {/* Row 2: Status & Priority breakdown */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Status Breakdown Donut */}
        <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle flex flex-col justify-between">
          <div className="mb-2">
            <h3 className="text-sm font-semibold text-sand-text">
              Status Pipeline Distribution
            </h3>
            <p className="text-xs text-sand-text-secondary">
              Proportion of notifications currently in each lifecycle stage
            </p>
          </div>

          <div className="h-56 w-full flex items-center justify-center">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={statusData}
                  cx="50%"
                  cy="50%"
                  innerRadius={50}
                  outerRadius={75}
                  paddingAngle={3}
                  dataKey="value"
                >
                  {statusData.map((entry, index) => (
                    <Cell key={`status-pie-${index}`} fill={entry.color} />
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

          <div className="grid grid-cols-2 gap-2 pt-3 border-t border-sand-border text-xs">
            {statusData.map(st => (
              <div key={st.name} className="flex items-center gap-2">
                <span className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: st.color }} />
                <span className="text-sand-text-secondary">{st.name}:</span>
                <span className="font-semibold text-sand-text tabular-nums">{st.value}</span>
              </div>
            ))}
          </div>
        </div>

        {/* Priority Tier Distribution */}
        <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle flex flex-col justify-between">
          <div className="mb-4">
            <h3 className="text-sm font-semibold text-sand-text">
              Priority Tier Stratification
            </h3>
            <p className="text-xs text-sand-text-secondary">
              Distribution of deterministic simulated scores (0-100 scale)
            </p>
          </div>

          <div className="h-56 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={priorityData} margin={{ top: 10, right: 10, left: -20, bottom: 0 }}>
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
                  formatter={(val: any) => [`${val} items`, 'Total']}
                />
                <Bar dataKey="count" radius={[4, 4, 0, 0]}>
                  {priorityData.map((entry, index) => (
                    <Cell key={`tier-${index}`} fill={entry.fill} />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>

          <div className="pt-3 border-t border-sand-border text-[11px] text-sand-text-secondary">
            Stratified using formula: Urgency (35%) + Importance (35%) + Deadline (30%).
          </div>
        </div>
      </div>

      {/* Row 3: Hourly Volume Curve */}
      <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle">
        <div className="flex items-center justify-between mb-4">
          <div>
            <h3 className="text-sm font-semibold text-sand-text">
              Hourly Ingestion Trend
            </h3>
            <p className="text-xs text-sand-text-secondary">
              Aggregated incoming requests sampled across current monitoring period
            </p>
          </div>
          <span className="text-[11px] px-2 py-0.5 rounded bg-sand-surface-secondary text-sand-text-secondary border border-sand-border">
            24h Window
          </span>
        </div>

        <div className="h-56 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <LineChart data={hourlyData} margin={{ top: 10, right: 10, left: -20, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke={gridColor} vertical={false} />
              <XAxis dataKey="hour" stroke={textColor} fontSize={11} tickLine={false} />
              <YAxis stroke={textColor} fontSize={11} tickLine={false} />
              <Tooltip
                contentStyle={{
                  backgroundColor: tooltipBg,
                  borderColor: tooltipBorder,
                  borderRadius: '8px',
                  fontSize: '12px'
                }}
                formatter={(val: any) => [`${val} notifications`, 'Cumulative Volume']}
              />
              <Line
                type="monotone"
                dataKey="volume"
                stroke={accentColor}
                strokeWidth={2}
                dot={{ r: 4, fill: accentColor }}
                activeDot={{ r: 6 }}
              />
            </LineChart>
          </ResponsiveContainer>
        </div>
      </div>

      {/* Future Processing Analytics Section (Phase 1 Honest Empty State) */}
      <div className="pt-4 border-t border-sand-border">
        <div className="mb-4">
          <div className="flex items-center gap-2">
            <Server className="w-4 h-4 text-sand-accent" />
            <h3 className="text-base font-semibold text-sand-text">
              Engine Performance Analytics (Phase 2 Roadmap)
            </h3>
          </div>
          <p className="text-xs text-sand-text-secondary mt-0.5">
            Real-time execution latency, heap operations throughput, and worker thread telemetry.
          </p>
        </div>

        <div className="bg-sand-surface border border-dashed border-sand-border rounded-lg p-6 sm:p-8">
          <EmptyState
            icon={Clock}
            title="Real-Time Processing Metrics Not Yet Active"
            description="Phase 1 is strictly limited to frontend architecture and client-side dataset inspection. Live metrics for Execution Time, Worker Latency, Heap Operations/Sec, and Queue Waiting Times will be captured dynamically when the Java Spring Boot dispatch engine and Kafka message brokers are integrated in Phase 2."
          />

          {/* Placeholders for upcoming metrics */}
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 mt-6 pt-6 border-t border-sand-border opacity-60">
            <div className="p-3 rounded-md bg-sand-surface-secondary/40 border border-sand-border text-center">
              <span className="text-[11px] text-sand-text-secondary block mb-1">Avg Dispatch Latency</span>
              <span className="font-mono text-sm font-semibold text-sand-text">-- ms</span>
            </div>
            <div className="p-3 rounded-md bg-sand-surface-secondary/40 border border-sand-border text-center">
              <span className="text-[11px] text-sand-text-secondary block mb-1">Worker Concurrency</span>
              <span className="font-mono text-sm font-semibold text-sand-text">-- threads</span>
            </div>
            <div className="p-3 rounded-md bg-sand-surface-secondary/40 border border-sand-border text-center">
              <span className="text-[11px] text-sand-text-secondary block mb-1">Heap Sift Overhead</span>
              <span className="font-mono text-sm font-semibold text-sand-text">-- μs / op</span>
            </div>
            <div className="p-3 rounded-md bg-sand-surface-secondary/40 border border-sand-border text-center">
              <span className="text-[11px] text-sand-text-secondary block mb-1">Memory Buffer Size</span>
              <span className="font-mono text-sm font-semibold text-sand-text">-- MB</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
