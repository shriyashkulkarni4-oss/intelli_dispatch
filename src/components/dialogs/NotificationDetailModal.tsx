import React, { useEffect } from 'react';
import { X, Clock, AlertTriangle, ShieldCheck, Tag, Info, User, Layers } from 'lucide-react';
import { NotificationItem, NotificationStatus } from '../../types/notification';
import { StatusBadge } from '../feedback/StatusBadge';
import { PriorityBadge } from '../cards/PriorityBadge';
import { formatDate } from '../../utils/formatters';

interface NotificationDetailModalProps {
  notification: NotificationItem | null;
  isOpen: boolean;
  onClose: () => void;
  onUpdateStatus?: (id: string, newStatus: NotificationStatus) => void;
}

export const NotificationDetailModal: React.FC<NotificationDetailModalProps> = ({
  notification,
  isOpen,
  onClose,
  onUpdateStatus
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

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-sand-sidebar/60 backdrop-blur-[2px] transition-opacity"
      role="dialog"
      aria-modal="true"
      aria-labelledby="modal-title"
      onClick={onClose}
    >
      <div
        className="bg-sand-surface border border-sand-border rounded-xl shadow-modal w-full max-w-2xl max-h-[90vh] flex flex-col overflow-hidden text-sand-text animate-in fade-in zoom-in-95 duration-150"
        onClick={e => e.stopPropagation()}
      >
        {/* Header */}
        <div className="flex items-center justify-between px-6 py-4 border-b border-sand-border bg-sand-surface-secondary/40">
          <div className="flex items-center gap-3">
            <span className="font-mono text-xs px-2 py-0.5 rounded bg-sand-muted/50 border border-sand-border text-sand-text-secondary font-medium">
              {notification.id}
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

        {/* Content */}
        <div className="p-6 overflow-y-auto space-y-6">
          {/* Main Message */}
          <div>
            <h4 className="text-xs font-semibold text-sand-text-secondary uppercase tracking-wider mb-2">
              Message Content
            </h4>
            <div className="p-3.5 rounded-lg bg-sand-surface-secondary/50 border border-sand-border text-sm leading-relaxed text-sand-text select-text">
              {notification.message}
            </div>
          </div>

          {/* Key Attributes Grid */}
          <div className="grid grid-cols-2 sm:grid-cols-3 gap-4 text-xs">
            <div className="p-3 rounded-lg border border-sand-border bg-sand-surface">
              <span className="text-sand-text-secondary flex items-center gap-1.5 mb-1">
                <Tag className="w-3.5 h-3.5" /> Source
              </span>
              <span className="font-semibold text-sand-text text-sm">
                {notification.source}
              </span>
            </div>

            <div className="p-3 rounded-lg border border-sand-border bg-sand-surface">
              <span className="text-sand-text-secondary flex items-center gap-1.5 mb-1">
                <User className="w-3.5 h-3.5" /> Sender
              </span>
              <span className="font-semibold text-sand-text text-sm truncate block" title={notification.sender}>
                {notification.sender}
              </span>
            </div>

            <div className="p-3 rounded-lg border border-sand-border bg-sand-surface">
              <span className="text-sand-text-secondary flex items-center gap-1.5 mb-1">
                <Layers className="w-3.5 h-3.5" /> Category
              </span>
              <span className="font-semibold text-sand-text text-sm">
                {notification.category}
              </span>
            </div>
          </div>

          {/* Scoring & Priority Breakdown */}
          <div className="p-4 rounded-lg border border-sand-border bg-sand-surface-secondary/20 space-y-3">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <span className="text-xs font-semibold text-sand-text uppercase tracking-wider">
                  Simulated Priority Score
                </span>
                <span className="text-[11px] px-1.5 py-0.5 rounded bg-sand-accent-soft text-sand-text font-medium">
                  Deterministic Mock
                </span>
              </div>
              <PriorityBadge score={notification.priorityScore} />
            </div>

            {/* Score parameters */}
            <div className="grid grid-cols-3 gap-3 pt-2 border-t border-sand-border text-center text-xs">
              <div>
                <span className="text-sand-text-secondary block mb-0.5">Urgency</span>
                <span className="font-bold text-sand-text text-sm tabular-nums">
                  {notification.urgency} / 5
                </span>
              </div>
              <div>
                <span className="text-sand-text-secondary block mb-0.5">Base Importance</span>
                <span className="font-bold text-sand-text text-sm tabular-nums">
                  {notification.baseImportance} / 5
                </span>
              </div>
              <div>
                <span className="text-sand-text-secondary block mb-0.5">Deadline In</span>
                <span className="font-bold text-sand-text text-sm tabular-nums">
                  {notification.deadlineHours} hrs
                </span>
              </div>
            </div>

            <p className="text-[11px] text-sand-text-secondary italic pt-1">
              * Score = Urgency (max 35) + Base Importance (max 35) + Deadline Proximity (max 30). Clamped to 0–100.
            </p>
          </div>

          {/* Failure Alert if Failed */}
          {notification.status === 'failed' && notification.failureReason && (
            <div className="p-3.5 rounded-lg bg-status-failed-bg text-status-failed-text border border-current/20 text-xs flex items-start gap-2.5">
              <AlertTriangle className="w-4 h-4 flex-shrink-0 mt-0.5" />
              <div>
                <span className="font-semibold block mb-0.5">Dispatch Failure Reason</span>
                <span>{notification.failureReason}</span>
              </div>
            </div>
          )}

          {/* Timestamps */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs text-sand-text-secondary pt-2 border-t border-sand-border">
            <div className="flex items-center gap-2">
              <Clock className="w-3.5 h-3.5" />
              <span>Created: <strong className="text-sand-text font-normal">{formatDate(notification.createdAt)}</strong></span>
            </div>
            <div className="flex items-center gap-2">
              <ShieldCheck className="w-3.5 h-3.5" />
              <span>
                Processed:{' '}
                <strong className="text-sand-text font-normal">
                  {notification.processedAt ? formatDate(notification.processedAt) : 'Pending Dispatch'}
                </strong>
              </span>
            </div>
          </div>

          {/* Interactive Client-side Demo Status Changer */}
          {onUpdateStatus && (
            <div className="pt-3 border-t border-sand-border">
              <div className="flex items-center justify-between mb-2">
                <span className="text-xs font-medium text-sand-text-secondary">
                  Simulate Status Transition (Demo Test):
                </span>
              </div>
              <div className="flex flex-wrap gap-2">
                {(['pending', 'processing', 'processed', 'failed'] as NotificationStatus[]).map(st => (
                  <button
                    key={st}
                    onClick={() => onUpdateStatus(notification.id, st)}
                    className={`px-2.5 py-1 text-xs rounded-md border font-medium transition-colors ${
                      notification.status === st
                        ? 'bg-sand-accent text-white dark:text-sand-text border-sand-accent'
                        : 'bg-sand-surface border-sand-border text-sand-text-secondary hover:text-sand-text hover:border-sand-border-strong'
                    }`}
                  >
                    Mark as {st.charAt(0).toUpperCase() + st.slice(1)}
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>

        {/* Footer */}
        <div className="flex items-center justify-end px-6 py-3 border-t border-sand-border bg-sand-surface-secondary/20">
          <button
            onClick={onClose}
            className="px-4 py-1.5 text-xs font-medium rounded-md bg-sand-surface-secondary text-sand-text border border-sand-border hover:bg-sand-muted/50 transition-colors"
          >
            Close Details
          </button>
        </div>
      </div>
    </div>
  );
};
