import React, { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  ArrowUpDown,
  CheckCircle2,
  Clock,
  Crown,
  PauseCircle,
  Search,
  Send,
  ShieldAlert,
  Sparkles,
  Tag,
  Trash2,
  User,
} from 'lucide-react';
import { useNotifications } from '../state/NotificationProvider';
import { PriorityBadge } from '../components/cards/PriorityBadge';
import { StatusBadge } from '../components/feedback/StatusBadge';
import { NotificationDetailModal } from '../components/dialogs/NotificationDetailModal';
import { EmptyState } from '../components/feedback/EmptyState';
import { PlatformLogo } from '../components/icons/PlatformLogos';
import { RankedNotification, RankingLens } from '../types/notification';
import { formatDate, formatDeadline, formatRelativeTime } from '../utils/formatters';
import { getPlatformMeta } from '../utils/platformMeta';

const PLATFORM_TABS = [
  { id: 'all', label: 'All' },
  { id: 'whatsapp', label: 'WhatsApp' },
  { id: 'telegram', label: 'Telegram' },
  { id: 'gmail', label: 'Gmail' },
  { id: 'linkedin', label: 'LinkedIn' },
  { id: 'instagram', label: 'Instagram' },
];

const LENS_OPTIONS: { id: RankingLens; label: string }[] = [
  { id: 'smart', label: 'Smart Rank (MergeSort)' },
  { id: 'priority', label: 'Priority Score (MergeSort)' },
  { id: 'edf', label: 'Earliest Deadline (EDF)' },
  { id: 'knapsack', label: 'Best Batch (0/1 Knapsack DP)' },
  { id: 'fifo', label: 'Arrival Order (FIFO)' },
];

export const OverviewPage: React.FC = () => {
  const navigate = useNavigate();
  const {
    notifications,
    daaInsights,
    availability,
    updateAvailability,
    lens,
    setLens,
    platformFilter,
    setPlatformFilter,
    stats,
    loading,
    error,
    clearAllNotifications,
    refreshAll,
  } = useNotifications();

  const [searchQuery, setSearchQuery] = useState('');
  const [showHeld, setShowHeld] = useState(true);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [mobileModalItem, setMobileModalItem] = useState<RankedNotification | null>(null);

  useEffect(() => {
    const mode = availability?.mode || 'AVAILABLE';
    setShowHeld(mode === 'AVAILABLE');
  }, [availability?.mode]);

  const visibleItems = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return notifications.filter(item => {
      if (!showHeld && item.breakdown?.deferredByAvailability) return false;
      if (q) {
        return (
          item.sender.toLowerCase().includes(q) ||
          item.message.toLowerCase().includes(q) ||
          item.platform.toLowerCase().includes(q)
        );
      }
      return true;
    });
  }, [notifications, showHeld, searchQuery]);

  useEffect(() => {
    if (visibleItems.length === 0) {
      setSelectedId(null);
      return;
    }
    if (!selectedId || !visibleItems.some(n => n.id === selectedId)) {
      setSelectedId(visibleItems[0].id);
    }
  }, [visibleItems, selectedId]);

  const activeItem = useMemo(
    () => visibleItems.find(n => n.id === selectedId) || visibleItems[0] || null,
    [visibleItems, selectedId]
  );

  const urgentCount = useMemo(
    () => notifications.filter(n => n.deadlineHours <= 4 || n.urgency >= 4).length,
    [notifications]
  );

  const openSendPage = () => {
    navigate('/send');
  };

  return (
    <div className="space-y-4">
      {error && (
        <div className="p-3.5 rounded-xl bg-rose-500/10 border border-rose-500/30 text-rose-800 dark:text-rose-300 text-xs flex items-center justify-between gap-4">
          <span>{error}</span>
          <button
            onClick={() => refreshAll()}
            className="px-3 py-1 rounded-md bg-rose-600 text-white font-semibold"
          >
            Retry
          </button>
        </div>
      )}

      {/* Compact Toolbar: Search, Platforms, Sort Lens */}
      <div className="bg-sand-surface border border-sand-border rounded-xl p-3.5 shadow-subtle space-y-3">
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3">
          <div className="relative flex-1 max-w-md">
            <Search className="w-4 h-4 text-sand-text-secondary absolute left-3 top-2.5" />
            <input
              type="text"
              value={searchQuery}
              onChange={e => setSearchQuery(e.target.value)}
              placeholder="Search sender, message, or platform..."
              className="w-full pl-9 pr-3 py-2 rounded-lg bg-sand-surface-secondary border border-sand-border text-xs text-sand-text focus:outline-none focus:ring-1 focus:ring-sand-accent"
            />
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <div className="flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg bg-sand-surface-secondary border border-sand-border text-xs">
              <ArrowUpDown className="w-3.5 h-3.5 text-sand-accent" />
              <select
                value={lens}
                onChange={e => setLens(e.target.value as RankingLens)}
                aria-label="Ranking order"
                className="bg-transparent font-semibold text-sand-text focus:outline-none cursor-pointer"
              >
                {LENS_OPTIONS.map(opt => (
                  <option key={opt.id} value={opt.id} className="bg-sand-surface text-sand-text">
                    {opt.label}
                  </option>
                ))}
              </select>
            </div>

            <button
              onClick={openSendPage}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold bg-sand-surface-secondary hover:bg-sand-muted/50 text-sand-text border border-sand-border transition-colors"
            >
              <Send className="w-3.5 h-3.5 text-sand-accent" />
              Send Message
            </button>

            {notifications.length > 0 && (
              <button
                onClick={() => clearAllNotifications()}
                className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-xs font-medium border border-sand-border text-sand-text-secondary hover:text-rose-600 hover:border-rose-400/50 transition-colors"
                title="Clear inbox"
              >
                <Trash2 className="w-3.5 h-3.5" />
              </button>
            )}
          </div>
        </div>

        <div className="flex flex-wrap items-center justify-between gap-3 pt-1 border-t border-sand-border/70">
          <div className="flex items-center gap-1.5 flex-wrap">
            {PLATFORM_TABS.map(tab => {
              const active = platformFilter === tab.id;
              return (
                <button
                  key={tab.id}
                  onClick={() => setPlatformFilter(tab.id)}
                  className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-medium border transition-all ${
                    active
                      ? 'bg-sand-text text-sand-bg border-sand-text shadow-sm'
                      : 'bg-sand-surface-secondary/70 text-sand-text-secondary border-sand-border hover:text-sand-text'
                  }`}
                >
                  {tab.id !== 'all' && <PlatformLogo platform={tab.id} className="w-3.5 h-3.5" />}
                  <span>{tab.label}</span>
                </button>
              );
            })}
          </div>

          <div className="flex items-center gap-3 text-[11px] text-sand-text-secondary">
            <span>
              <strong className="text-sand-text tabular-nums">{stats.visibleCount}</strong> surfaced
            </span>
            <span>·</span>
            <span>
              <strong className="text-sand-text tabular-nums">{urgentCount}</strong> urgent
            </span>
            {stats.deferredCount > 0 && (
              <>
                <span>·</span>
                <button
                  onClick={() => setShowHeld(v => !v)}
                  className="text-amber-700 dark:text-amber-300 font-semibold hover:underline"
                >
                  {showHeld ? `Hide ${stats.deferredCount} held` : `Show ${stats.deferredCount} held`}
                </button>
              </>
            )}
          </div>
        </div>
      </div>

      {/* Live DAA Insights Bar */}
      {daaInsights && daaInsights.itemCount > 0 && (
        <div className="bg-sand-surface border border-sand-border rounded-xl px-4 py-2.5 shadow-subtle flex flex-wrap items-center justify-between gap-2 text-[11px]">
          <span className="font-semibold text-sand-text flex items-center gap-1.5">
            <Sparkles className="w-3.5 h-3.5 text-sand-accent" />
            Live DAA Engine:
          </span>
          <div className="flex flex-wrap items-center gap-2 text-sand-text-secondary">
            <span className="px-2 py-0.5 rounded bg-sand-surface-secondary border border-sand-border">
              <strong className="text-sand-text">Binary Heap</strong> Top #{daaInsights.heapTopId}
            </span>
            <span className="px-2 py-0.5 rounded bg-sand-surface-secondary border border-sand-border">
              <strong className="text-sand-text">Inversions</strong> {daaInsights.priorityInversions} reordered vs FIFO
            </span>
            <span className="px-2 py-0.5 rounded bg-sand-surface-secondary border border-sand-border">
              <strong className="text-sand-text">Quickselect</strong> Top-{daaInsights.quickselectTopKIds.length} urgent
            </span>
            <span className="px-2 py-0.5 rounded bg-sand-surface-secondary border border-sand-border">
              <strong className="text-sand-text">EDF</strong> {daaInsights.edfMissedDeadlines} missed
            </span>
            <span className="px-2 py-0.5 rounded bg-sand-surface-secondary border border-sand-border">
              <strong className="text-sand-text">Knapsack DP</strong> {daaInsights.knapsackSelectedIds.length} optimal ({daaInsights.knapsackTotalCostMs}ms/{daaInsights.knapsackBudgetMs}ms)
            </span>
          </div>
        </div>
      )}

      {/* Main Split-Pane Inbox */}
      {loading ? (
        <div className="p-12 text-center text-sm text-sand-text-secondary bg-sand-surface border border-sand-border rounded-xl">
          Syncing your priority inbox...
        </div>
      ) : visibleItems.length === 0 && notifications.length > 0 ? (
        <div className="bg-sand-surface border border-sand-border rounded-xl p-8 text-center space-y-3">
          <div className="w-12 h-12 rounded-full bg-amber-500/15 text-amber-700 dark:text-amber-300 border border-amber-500/30 flex items-center justify-center mx-auto">
            <PauseCircle className="w-6 h-6" />
          </div>
          <h3 className="text-sm font-bold text-sand-text">
            Quiet in {availability?.mode.replace('_', ' ')} Mode
          </h3>
          <p className="text-xs text-sand-text-secondary max-w-md mx-auto">
            All <strong>{stats.deferredCount}</strong> incoming message(s) fell below your cutoff threshold and are safely held so you aren&apos;t interrupted.
          </p>
          <div className="flex items-center justify-center gap-2.5 pt-1">
            <button
              onClick={() => setShowHeld(true)}
              className="px-3.5 py-2 rounded-lg text-xs font-semibold bg-sand-surface-secondary border border-sand-border text-sand-text hover:bg-sand-muted/50"
            >
              Peek Held Messages
            </button>
            <button
              onClick={() => updateAvailability({ mode: 'AVAILABLE' })}
              className="px-3.5 py-2 rounded-lg text-xs font-semibold bg-sand-accent text-white hover:opacity-90"
            >
              Switch to Available
            </button>
          </div>
        </div>
      ) : visibleItems.length === 0 ? (
        <div className="bg-sand-surface border border-sand-border rounded-xl p-8">
          <EmptyState
            title="Waiting for real-time messages"
            description="Open Send Message from the sidebar, double-click WhatsApp, Telegram, Gmail, LinkedIn, GitHub, X, or Instagram, search a contact, and send a live message."
            actionText="Send a Message"
            onAction={openSendPage}
          />
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
          {/* Left: Ranked Message Feed */}
          <div className="lg:col-span-7 space-y-2.5">
            {visibleItems.map((item, idx) => {
              const meta = getPlatformMeta(item.platform);
              const b = item.breakdown;
              const held = b?.deferredByAvailability;
              const isSelected = activeItem?.id === item.id;

              return (
                <div
                  key={item.id}
                  onClick={() => {
                    setSelectedId(item.id);
                    if (window.innerWidth < 1024) {
                      setMobileModalItem(item);
                    }
                  }}
                  className={`cursor-pointer rounded-xl border p-4 transition-all ${
                    isSelected
                      ? 'bg-sand-surface border-sand-accent ring-1 ring-sand-accent shadow-md'
                      : held
                        ? 'bg-sand-surface/65 border-sand-border opacity-75 hover:opacity-100'
                        : 'bg-sand-surface border-sand-border hover:border-sand-accent/50 shadow-subtle'
                  }`}
                >
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex items-start gap-3 min-w-0 flex-1">
                      <div className="relative flex-shrink-0 mt-0.5">
                        <div className="w-10 h-10 rounded-xl bg-sand-surface-secondary border border-sand-border flex items-center justify-center">
                          <PlatformLogo platform={item.platform} className="w-6 h-6" />
                        </div>
                        <span className="absolute -top-1.5 -left-1.5 w-5 h-5 rounded-full bg-sand-text text-sand-bg text-[10px] font-mono font-bold flex items-center justify-center shadow-sm">
                          {idx + 1}
                        </span>
                      </div>

                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-1.5 flex-wrap">
                          <span className="text-sm font-bold text-sand-text truncate">
                            {item.sender}
                          </span>
                          {b?.vipSender && (
                            <Crown className="w-3.5 h-3.5 text-amber-500 flex-shrink-0" />
                          )}
                          <span className="text-[10px] px-1.5 py-0.5 rounded bg-sand-surface-secondary border border-sand-border text-sand-text-secondary">
                            {item.senderType === 'User' ? 'Friend' : item.senderType}
                          </span>
                          <span className="text-[11px] text-sand-text-secondary">
                            · {meta.label} · {formatRelativeTime(item.createdAt)}
                          </span>
                        </div>

                        <p className="text-xs sm:text-sm text-sand-text/90 mt-1 line-clamp-2 leading-relaxed">
                          {item.message}
                        </p>

                        <div className="flex flex-wrap items-center gap-1.5 mt-2.5">
                          <span className="inline-flex items-center gap-1 text-[11px] px-2 py-0.5 rounded-md bg-sand-surface-secondary border border-sand-border text-sand-text-secondary">
                            <Clock className="w-3 h-3 text-sand-accent" />
                            Due {formatDeadline(item.deadlineHours)}
                          </span>
                          {daaInsights?.quickselectTopKIds.includes(item.id) && (
                            <span className="inline-flex items-center gap-1 text-[10px] px-2 py-0.5 rounded-md bg-sand-accent/15 text-sand-accent border border-sand-accent/30 font-semibold">
                              Top-K Urgent
                            </span>
                          )}
                          {lens === 'knapsack' && daaInsights?.knapsackSelectedIds.includes(item.id) && (
                            <span className="inline-flex items-center gap-1 text-[10px] px-2 py-0.5 rounded-md bg-emerald-500/15 text-emerald-800 dark:text-emerald-300 border border-emerald-500/30 font-semibold">
                              DP Batch Pick
                            </span>
                          )}
                          {held && (
                            <span className="inline-flex items-center gap-1 text-[11px] px-2 py-0.5 rounded-md bg-amber-500/12 text-amber-800 dark:text-amber-300 border border-amber-500/30 font-medium">
                              <PauseCircle className="w-3 h-3" /> Held ({availability?.mode.replace('_', ' ')})
                            </span>
                          )}
                          {item.ratingSource?.startsWith('AI:') && (
                            <span className="inline-flex items-center gap-1 text-[10px] px-2 py-0.5 rounded-md bg-violet-500/12 text-violet-700 dark:text-violet-300 border border-violet-500/30 font-semibold">
                              <Sparkles className="w-2.5 h-2.5" /> AI Rated
                            </span>
                          )}
                        </div>
                      </div>
                    </div>

                    <div className="flex flex-col items-end gap-1.5 flex-shrink-0">
                      <PriorityBadge score={b?.effectiveScore ?? item.priorityScore} showTier={false} />
                      <span className="text-[10px] text-sand-text-secondary font-medium">
                        Urgency {item.urgency}/5
                      </span>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>

          {/* Right: Sticky Live Priority Inspector */}
          <div className="hidden lg:block lg:col-span-5 sticky top-20">
            {activeItem && (
              <div className="bg-sand-surface border border-sand-border rounded-xl shadow-subtle overflow-hidden">
                <div className="p-5 border-b border-sand-border bg-sand-surface-secondary/40 flex items-start justify-between gap-3">
                  <div className="flex items-center gap-3 min-w-0">
                    <div className="w-11 h-11 rounded-xl bg-sand-surface border border-sand-border flex items-center justify-center shadow-sm flex-shrink-0">
                      <PlatformLogo platform={activeItem.platform} className="w-6 h-6" />
                    </div>
                    <div className="min-w-0">
                      <div className="flex items-center gap-1.5">
                        <h3 className="text-sm font-bold text-sand-text truncate">
                          {activeItem.sender}
                        </h3>
                        {activeItem.breakdown?.vipSender && (
                          <Crown className="w-3.5 h-3.5 text-amber-500 flex-shrink-0" />
                        )}
                      </div>
                      <p className="text-xs text-sand-text-secondary">
                        {getPlatformMeta(activeItem.platform).label} ·{' '}
                        {activeItem.senderType === 'User' ? 'Friend' : activeItem.senderType} ·{' '}
                        {formatDate(activeItem.createdAt)}
                      </p>
                    </div>
                  </div>
                  <StatusBadge status={activeItem.status} size="sm" />
                </div>

                <div className="p-5 space-y-5">
                  <div className="p-4 rounded-xl bg-sand-surface-secondary/50 border border-sand-border text-sm leading-relaxed text-sand-text">
                    {activeItem.message}
                  </div>

                  <div className="grid grid-cols-3 gap-2.5 text-xs">
                    <div className="p-3 rounded-lg bg-sand-surface-secondary/40 border border-sand-border">
                      <span className="text-sand-text-secondary flex items-center gap-1 mb-0.5">
                        <Clock className="w-3 h-3 text-sand-accent" /> Deadline
                      </span>
                      <strong className="text-sand-text">
                        {formatDeadline(activeItem.deadlineHours)}
                      </strong>
                    </div>
                    <div className="p-3 rounded-lg bg-sand-surface-secondary/40 border border-sand-border">
                      <span className="text-sand-text-secondary flex items-center gap-1 mb-0.5">
                        <ShieldAlert className="w-3 h-3 text-sand-accent" /> Urgency
                      </span>
                      <strong className="text-sand-text">{activeItem.urgency} / 5</strong>
                    </div>
                    <div className="p-3 rounded-lg bg-sand-surface-secondary/40 border border-sand-border">
                      <span className="text-sand-text-secondary flex items-center gap-1 mb-0.5">
                        <User className="w-3 h-3 text-sand-accent" /> Importance
                      </span>
                      <strong className="text-sand-text">{activeItem.baseImportance} / 5</strong>
                    </div>
                  </div>

                  {activeItem.breakdown && (
                    <div className="p-4 rounded-xl border border-sand-border bg-sand-surface-secondary/25 space-y-3">
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-xs font-semibold text-sand-text flex items-center gap-1.5">
                          <Sparkles className="w-3.5 h-3.5 text-sand-accent" />
                          Why Ranked Here
                        </span>
                        <PriorityBadge score={activeItem.breakdown.effectiveScore} />
                      </div>

                      <div className="w-full h-2 rounded-full bg-sand-surface-secondary overflow-hidden">
                        <div
                          className="h-full rounded-full bg-sand-accent transition-all"
                          style={{
                            width: `${Math.min(100, Math.max(4, activeItem.breakdown.effectiveScore))}%`,
                          }}
                        />
                      </div>

                      <div className="grid grid-cols-5 gap-1.5 text-[11px]">
                        <div className="p-2 rounded-lg bg-sand-surface border border-sand-border text-center">
                          <span className="text-sand-text-secondary block">Urgency</span>
                          <strong className="tabular-nums">+{activeItem.breakdown.urgencyPoints}</strong>
                        </div>
                        <div className="p-2 rounded-lg bg-sand-surface border border-sand-border text-center">
                          <span className="text-sand-text-secondary block">Sender</span>
                          <strong className="tabular-nums">+{activeItem.breakdown.senderPoints}</strong>
                        </div>
                        <div className="p-2 rounded-lg bg-sand-surface border border-sand-border text-center">
                          <span className="text-sand-text-secondary block">Deadline</span>
                          <strong className="tabular-nums">+{activeItem.breakdown.deadlinePoints}</strong>
                        </div>
                        <div className="p-2 rounded-lg bg-sand-surface border border-sand-border text-center">
                          <span className="text-sand-text-secondary block">Platform</span>
                          <strong className="tabular-nums">
                            {activeItem.breakdown.platformPoints >= 0
                              ? `+${activeItem.breakdown.platformPoints}`
                              : activeItem.breakdown.platformPoints}
                          </strong>
                        </div>
                        <div className="p-2 rounded-lg bg-sand-surface border border-sand-border text-center">
                          <span className="text-sand-text-secondary block">Avail.</span>
                          <strong className="tabular-nums">
                            {activeItem.breakdown.availabilityAdjustment >= 0
                              ? `+${activeItem.breakdown.availabilityAdjustment}`
                              : activeItem.breakdown.availabilityAdjustment}
                          </strong>
                        </div>
                      </div>

                      <div className="flex items-center gap-1.5 text-xs pt-1">
                        {activeItem.breakdown.deferredByAvailability ? (
                          <span className="inline-flex items-center gap-1.5 text-amber-700 dark:text-amber-300 font-medium">
                            <PauseCircle className="w-3.5 h-3.5" />
                            {activeItem.breakdown.availabilityDecision}
                          </span>
                        ) : (
                          <span className="inline-flex items-center gap-1.5 text-emerald-700 dark:text-emerald-300 font-medium">
                            <CheckCircle2 className="w-3.5 h-3.5" />
                            {activeItem.breakdown.availabilityDecision}
                          </span>
                        )}
                      </div>

                      <div className="flex flex-wrap gap-1.5">
                        {activeItem.breakdown.reasons.map(reason => (
                          <span
                            key={reason}
                            className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[11px] bg-sand-surface border border-sand-border text-sand-text-secondary"
                          >
                            <Tag className="w-2.5 h-2.5 text-sand-accent" />
                            {reason}
                          </span>
                        ))}
                      </div>
                    </div>
                  )}

                  {activeItem.ratingSource && (
                    <div className="p-2.5 rounded-lg bg-sand-surface-secondary border border-sand-border text-[11px] space-y-1">
                      <div className="flex items-center justify-between gap-2">
                        <span className="font-semibold text-sand-text flex items-center gap-1">
                          <Sparkles className="w-3 h-3 text-sand-accent" />
                          Urgency &amp; Deadline Source
                        </span>
                        <span className="px-1.5 py-0.5 rounded bg-sand-surface border border-sand-border font-mono text-[10px] text-sand-text-secondary">
                          {activeItem.ratingSource}
                        </span>
                      </div>
                      {activeItem.aiReason && (
                        <p className="text-sand-text-secondary">{activeItem.aiReason}</p>
                      )}
                    </div>
                  )}

                  {activeItem.recipientUser && activeItem.recipientUser !== 'default-user' && (
                    <div className="text-[11px] text-sand-text-secondary flex items-center gap-1.5">
                      <Send className="w-3 h-3 text-sand-accent" />
                      Addressed to: <strong className="text-sand-text">{activeItem.recipientUser}</strong>
                    </div>
                  )}
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      <NotificationDetailModal
        notification={mobileModalItem}
        isOpen={Boolean(mobileModalItem)}
        onClose={() => setMobileModalItem(null)}
      />
    </div>
  );
};
