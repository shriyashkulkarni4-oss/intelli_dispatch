import React, { useEffect } from 'react';
import {
  X,
  Clock,
  AlertTriangle,
  ShieldCheck,
  Tag,
  User,
  Layers,
  Sparkles,
  CheckCircle2,
  PauseCircle,
} from 'lucide-react';
import { RankedNotification } from '../../types/notification';
import { StatusBadge } from '../feedback/StatusBadge';
import { PriorityBadge } from '../cards/PriorityBadge';
import { formatDate, formatDeadline } from '../../utils/formatters';
import { getPlatformMeta } from '../../utils/platformMeta';
import { PlatformLogo } from '../icons/PlatformLogos';

interface NotificationDetailModalProps {
  notification: RankedNotification | null;
  isOpen: boolean;
  onClose: () => void;
}

export const NotificationDetailModal: React.FC<NotificationDetailModalProps> = ({
  notification,
  isOpen,
  onClose,
}) => {
  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && isOpen) {
        onClose();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [isOpen, onClose]);

  if (!isOpen || !notification) return null;

  const meta = getPlatformMeta(notification.platform);
  const b = notification.breakdown;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-sand-sidebar/60 backdrop-blur-[2px]"
      role="dialog"
      aria-modal="true"
      onClick={onClose}
    >
      <div
        className="bg-sand-surface border border-sand-border rounded-xl shadow-modal w-full max-w-2xl max-h-[90vh] flex flex-col overflow-hidden text-sand-text"
        onClick={e => e.stopPropagation()}
      >
        <div className="flex items-center justify-between px-6 py-4 border-b border-sand-border bg-sand-surface-secondary/40">
          <div className="flex items-center gap-2.5 flex-wrap">
            <span className="font-mono text-xs px-2 py-0.5 rounded bg-sand-muted/50 border border-sand-border text-sand-text-secondary font-medium">
              #{notification.id}
            </span>
            <span
              className={`inline-flex items-center gap-1.5 px-2 py-0.5 rounded text-xs font-semibold border ${meta.badgeClasses}`}
            >
              <PlatformLogo platform={notification.platform} className="w-4 h-4" />
              {meta.label}
            </span>
            <StatusBadge status={notification.status} />
          </div>
          <button
            onClick={onClose}
            className="p-1.5 text-sand-text-secondary hover:text-sand-text rounded-md hover:bg-sand-muted/30 transition-colors"
            aria-label="Close dialog"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-6 overflow-y-auto space-y-5">
          <div>
            <h4 className="text-xs font-semibold text-sand-text-secondary uppercase tracking-wider mb-2">
              Message Content
            </h4>
            <div className="p-3.5 rounded-lg bg-sand-surface-secondary/50 border border-sand-border text-sm leading-relaxed text-sand-text select-text">
              {notification.message}
            </div>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 gap-3 text-xs">
            <div className="p-3 rounded-lg border border-sand-border bg-sand-surface">
              <span className="text-sand-text-secondary flex items-center gap-1.5 mb-1">
                <User className="w-3.5 h-3.5" /> Sender
              </span>
              <span className="font-semibold text-sand-text text-sm block truncate">
                {notification.sender}
              </span>
              <span className="text-[11px] text-sand-text-secondary">
                Role: {notification.senderType}
              </span>
            </div>

            <div className="p-3 rounded-lg border border-sand-border bg-sand-surface">
              <span className="text-sand-text-secondary flex items-center gap-1.5 mb-1">
                <Clock className="w-3.5 h-3.5" /> Deadline
              </span>
              <span className="font-semibold text-sand-text text-sm block">
                Due in {formatDeadline(notification.deadlineHours)}
              </span>
              <span className="text-[11px] text-sand-text-secondary">
                Urgency {notification.urgency}/5
              </span>
            </div>

            <div className="p-3 rounded-lg border border-sand-border bg-sand-surface">
              <span className="text-sand-text-secondary flex items-center gap-1.5 mb-1">
                <Layers className="w-3.5 h-3.5" /> Category
              </span>
              <span className="font-semibold text-sand-text text-sm block">
                {notification.category}
              </span>
              <span className="text-[11px] text-sand-text-secondary">
                Cost: {notification.processingCostMs} ms
              </span>
            </div>
          </div>

          {b && (
            <div className="p-4 rounded-xl border border-sand-border bg-sand-surface-secondary/35 space-y-3">
              <div className="flex items-center justify-between gap-2 flex-wrap">
                <span className="text-xs font-semibold uppercase tracking-wider text-sand-text flex items-center gap-1.5">
                  <Sparkles className="w-3.5 h-3.5 text-sand-accent" />
                  Priority &amp; Availability Breakdown
                </span>
                <div className="flex items-center gap-2">
                  <PriorityBadge score={b.effectiveScore} />
                  {b.deferredByAvailability ? (
                    <span className="inline-flex items-center gap-1 text-[11px] font-medium px-2 py-0.5 rounded bg-amber-500/15 text-amber-800 dark:text-amber-300 border border-amber-500/30">
                      <PauseCircle className="w-3 h-3" /> {b.availabilityDecision}
                    </span>
                  ) : (
                    <span className="inline-flex items-center gap-1 text-[11px] font-medium px-2 py-0.5 rounded bg-emerald-500/15 text-emerald-800 dark:text-emerald-300 border border-emerald-500/30">
                      <CheckCircle2 className="w-3 h-3" /> {b.availabilityDecision}
                    </span>
                  )}
                </div>
              </div>

              <div className="grid grid-cols-2 sm:grid-cols-5 gap-2 text-xs">
                <div className="p-2.5 rounded-lg bg-sand-surface border border-sand-border">
                  <span className="text-sand-text-secondary block">Urgency</span>
                  <span className="font-bold tabular-nums text-sand-text">+{b.urgencyPoints} pts</span>
                </div>
                <div className="p-2.5 rounded-lg bg-sand-surface border border-sand-border">
                  <span className="text-sand-text-secondary block">Sender</span>
                  <span className="font-bold tabular-nums text-sand-text">+{b.senderPoints} pts</span>
                </div>
                <div className="p-2.5 rounded-lg bg-sand-surface border border-sand-border">
                  <span className="text-sand-text-secondary block">Deadline</span>
                  <span className="font-bold tabular-nums text-sand-text">+{b.deadlinePoints} pts</span>
                </div>
                <div className="p-2.5 rounded-lg bg-sand-surface border border-sand-border">
                  <span className="text-sand-text-secondary block">Platform</span>
                  <span className="font-bold tabular-nums text-sand-text">
                    {b.platformPoints >= 0 ? `+${b.platformPoints}` : b.platformPoints} pts
                  </span>
                </div>
                <div className="p-2.5 rounded-lg bg-sand-surface border border-sand-border">
                  <span className="text-sand-text-secondary block">Availability</span>
                  <span className="font-bold tabular-nums text-sand-text">
                    {b.availabilityAdjustment >= 0 ? `+${b.availabilityAdjustment}` : b.availabilityAdjustment} pts
                  </span>
                </div>
              </div>

              <div className="flex flex-wrap gap-1.5 pt-1">
                {b.reasons.map(reason => (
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

          {notification.failureReason && (
            <div className="p-3 rounded-lg bg-rose-500/10 border border-rose-500/30 text-xs text-rose-800 dark:text-rose-300 flex items-center gap-2">
              <AlertTriangle className="w-4 h-4 flex-shrink-0" />
              <span>Failure reason: {notification.failureReason}</span>
            </div>
          )}

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs text-sand-text-secondary pt-2 border-t border-sand-border">
            <div className="flex items-center gap-1.5">
              <ShieldCheck className="w-3.5 h-3.5 text-sand-accent" />
              <span>Received: {formatDate(notification.createdAt)}</span>
            </div>
            <div>
              Attempts: <strong className="text-sand-text">{notification.attempts}</strong>
              {notification.processedAt && (
                <span> · Delivered: {formatDate(notification.processedAt)}</span>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
