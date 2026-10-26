import React, { useState, useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Send,
  RotateCcw,
  ArrowLeft,
  CheckCircle2,
  Info,
  Sliders,
  AlertCircle,
  Eye
} from 'lucide-react';
import { useNotifications } from '../state/NotificationProvider';
import {
  NotificationSource,
  NotificationCategory,
  NotificationItem
} from '../types/notification';
import { calculateSimulatedPriorityScore, getPriorityTier } from '../utils/priorityScore';
import { PriorityBadge } from '../components/cards/PriorityBadge';
import { NotificationDetailModal } from '../components/dialogs/NotificationDetailModal';

export const SubmitNotificationPage: React.FC = () => {
  const navigate = useNavigate();
  const { addNotification, updateStatus } = useNotifications();

  // Form states
  const [source, setSource] = useState<NotificationSource>('System Alert');
  const [sender, setSender] = useState('');
  const [message, setMessage] = useState('');
  const [category, setCategory] = useState<NotificationCategory>('System');
  const [urgency, setUrgency] = useState<number>(3);
  const [baseImportance, setBaseImportance] = useState<number>(3);
  const [deadlineHours, setDeadlineHours] = useState<number>(12);

  // Form submission feedback
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [submittedNotification, setSubmittedNotification] = useState<NotificationItem | null>(null);
  const [viewDetailModalOpen, setViewDetailModalOpen] = useState(false);

  // Live Simulated Priority Score calculation
  const liveScore = useMemo(() => {
    return calculateSimulatedPriorityScore(urgency, baseImportance, deadlineHours);
  }, [urgency, baseImportance, deadlineHours]);

  const liveTier = getPriorityTier(liveScore);

  const validate = (): boolean => {
    const errs: Record<string, string> = {};

    if (!sender.trim()) {
      errs.sender = 'Sender or emitting service name is required.';
    } else if (sender.trim().length > 60) {
      errs.sender = 'Sender name must be 60 characters or fewer.';
    }

    if (!message.trim()) {
      errs.message = 'Notification message payload is required.';
    } else if (message.trim().length < 5) {
      errs.message = 'Message must be at least 5 characters.';
    }

    if (deadlineHours < 0 || isNaN(deadlineHours)) {
      errs.deadlineHours = 'Hours remaining must be a non-negative number.';
    }

    setErrors(errs);
    return Object.keys(errs).length === 0;
  };

  const handleResetForm = () => {
    setSource('System Alert');
    setSender('');
    setMessage('');
    setCategory('System');
    setUrgency(3);
    setBaseImportance(3);
    setDeadlineHours(12);
    setErrors({});
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!validate() || isSubmitting) return;

    setIsSubmitting(true);

    // Simulate short processing feedback (250ms) to prevent double clicks
    setTimeout(() => {
      const created = addNotification({
        source,
        sender,
        message,
        category,
        urgency,
        baseImportance,
        deadlineHours
      });

      setSubmittedNotification(created);
      setIsSubmitting(false);
      handleResetForm();
    }, 250);
  };

  return (
    <div className="space-y-6 max-w-4xl">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-2 border-b border-sand-border">
        <div>
          <button
            onClick={() => navigate('/notifications')}
            className="inline-flex items-center gap-1.5 text-xs text-sand-text-secondary hover:text-sand-text transition-colors mb-2"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            Back to Notifications
          </button>
          <h2 className="text-xl sm:text-2xl font-bold text-sand-text">
            Submit Notification
          </h2>
          <p className="text-xs sm:text-sm text-sand-text-secondary mt-1">
            Ingest a new notification payload into the simulated priority queue.
          </p>
        </div>
      </div>

      {/* Success Notification Banner */}
      {submittedNotification && (
        <div className="p-4 rounded-lg bg-status-success-bg border border-current/20 text-status-success-text text-xs flex flex-col sm:flex-row sm:items-center justify-between gap-3 animate-in fade-in duration-200">
          <div className="flex items-start sm:items-center gap-2.5">
            <CheckCircle2 className="w-5 h-5 flex-shrink-0" />
            <div>
              <span className="font-semibold text-sm block">
                Notification Enqueued Successfully
              </span>
              <span>
                Generated ID: <strong>{submittedNotification.id}</strong> with Simulated Priority Score{' '}
                <strong>{submittedNotification.priorityScore}</strong> ({submittedNotification.category}).
              </span>
            </div>
          </div>

          <div className="flex items-center gap-2">
            <button
              onClick={() => setViewDetailModalOpen(true)}
              className="px-3 py-1.5 rounded-md bg-white/60 dark:bg-black/20 text-status-success-text font-medium hover:bg-white/80 transition-colors flex items-center gap-1"
            >
              <Eye className="w-3.5 h-3.5" />
              View Notification
            </button>
            <button
              onClick={() => setSubmittedNotification(null)}
              className="px-2 py-1.5 rounded-md text-sand-text-secondary hover:text-sand-text"
            >
              Dismiss
            </button>
          </div>
        </div>
      )}

      {/* Main Grid: Form on Left, Live Score Card on Right */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Form Container */}
        <div className="lg:col-span-2 bg-sand-surface border border-sand-border rounded-lg p-5 sm:p-6 shadow-subtle">
          <form onSubmit={handleSubmit} className="space-y-5">
            {/* Source & Sender Row */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="block text-xs font-semibold text-sand-text mb-1.5">
                  Source Channel <span className="text-rose-500">*</span>
                </label>
                <select
                  value={source}
                  onChange={e => setSource(e.target.value as NotificationSource)}
                  className="w-full py-2 px-3 text-xs bg-sand-surface border border-sand-border rounded-md text-sand-text focus:outline-none focus:border-sand-border-strong"
                >
                  <option value="System Alert">System Alert</option>
                  <option value="Email">Email</option>
                  <option value="GitHub">GitHub</option>
                  <option value="College Portal">College Portal</option>
                  <option value="Chat">Chat</option>
                  <option value="Other">Other</option>
                </select>
                <p className="mt-1 text-[11px] text-sand-text-secondary">
                  Originating ingestion vector.
                </p>
              </div>

              <div>
                <label className="block text-xs font-semibold text-sand-text mb-1.5">
                  Sender or Emitting System <span className="text-rose-500">*</span>
                </label>
                <input
                  type="text"
                  value={sender}
                  onChange={e => {
                    setSender(e.target.value);
                    if (errors.sender) setErrors(prev => ({ ...prev, sender: '' }));
                  }}
                  placeholder="e.g., redis-sentinel, prof.john@univ.edu"
                  className={`w-full py-2 px-3 text-xs bg-sand-surface border ${
                    errors.sender ? 'border-rose-500' : 'border-sand-border'
                  } rounded-md text-sand-text focus:outline-none focus:border-sand-border-strong`}
                />
                {errors.sender ? (
                  <p className="mt-1 text-[11px] text-rose-500">{errors.sender}</p>
                ) : (
                  <p className="mt-1 text-[11px] text-sand-text-secondary">
                    Individual identity or daemon service name.
                  </p>
                )}
              </div>
            </div>

            {/* Category */}
            <div>
              <label className="block text-xs font-semibold text-sand-text mb-1.5">
                Category <span className="text-rose-500">*</span>
              </label>
              <div className="grid grid-cols-2 sm:grid-cols-5 gap-2">
                {(['System', 'Development', 'Academic', 'Personal', 'General'] as NotificationCategory[]).map(cat => (
                  <button
                    type="button"
                    key={cat}
                    onClick={() => setCategory(cat)}
                    className={`py-2 px-2 text-xs rounded-md border font-medium text-center transition-colors ${
                      category === cat
                        ? 'bg-sand-accent text-white dark:text-sand-text border-sand-accent'
                        : 'bg-sand-surface border-sand-border text-sand-text-secondary hover:text-sand-text hover:bg-sand-surface-secondary/50'
                    }`}
                  >
                    {cat}
                  </button>
                ))}
              </div>
            </div>

            {/* Message Textarea */}
            <div>
              <label className="block text-xs font-semibold text-sand-text mb-1.5">
                Message Content / Payload <span className="text-rose-500">*</span>
              </label>
              <textarea
                rows={3}
                value={message}
                onChange={e => {
                  setMessage(e.target.value);
                  if (errors.message) setErrors(prev => ({ ...prev, message: '' }));
                }}
                placeholder="Enter the alert notification message, instructions, or payload..."
                className={`w-full py-2 px-3 text-xs bg-sand-surface border ${
                  errors.message ? 'border-rose-500' : 'border-sand-border'
                } rounded-md text-sand-text focus:outline-none focus:border-sand-border-strong`}
              />
              {errors.message ? (
                <p className="mt-1 text-[11px] text-rose-500">{errors.message}</p>
              ) : (
                <p className="mt-1 text-[11px] text-sand-text-secondary">
                  Detailed body payload dispatched to queues.
                </p>
              )}
            </div>

            {/* Urgency & Base Importance Sliders */}
            <div className="p-4 rounded-lg bg-sand-surface-secondary/30 border border-sand-border space-y-4">
              <div className="flex items-center gap-2 pb-1 border-b border-sand-border">
                <Sliders className="w-4 h-4 text-sand-accent" />
                <span className="text-xs font-semibold text-sand-text">
                  Priority Parameter Scoring
                </span>
              </div>

              {/* Urgency */}
              <div>
                <div className="flex items-center justify-between mb-1.5">
                  <label className="text-xs font-medium text-sand-text">
                    Urgency Rating (1–5)
                  </label>
                  <span className="text-xs font-bold text-sand-text tabular-nums px-2 py-0.5 rounded bg-sand-surface border border-sand-border">
                    {urgency} / 5
                  </span>
                </div>
                <input
                  type="range"
                  min="1"
                  max="5"
                  step="1"
                  value={urgency}
                  onChange={e => setUrgency(Number(e.target.value))}
                  className="w-full accent-sand-accent cursor-pointer"
                />
                <div className="flex justify-between text-[10px] text-sand-text-secondary mt-1">
                  <span>1: Low urgency</span>
                  <span>3: Normal</span>
                  <span>5: Immediate dispatch</span>
                </div>
              </div>

              {/* Base Importance */}
              <div>
                <div className="flex items-center justify-between mb-1.5">
                  <label className="text-xs font-medium text-sand-text">
                    Base Importance (1–5)
                  </label>
                  <span className="text-xs font-bold text-sand-text tabular-nums px-2 py-0.5 rounded bg-sand-surface border border-sand-border">
                    {baseImportance} / 5
                  </span>
                </div>
                <input
                  type="range"
                  min="1"
                  max="5"
                  step="1"
                  value={baseImportance}
                  onChange={e => setBaseImportance(Number(e.target.value))}
                  className="w-full accent-sand-accent cursor-pointer"
                />
                <div className="flex justify-between text-[10px] text-sand-text-secondary mt-1">
                  <span>1: Informational</span>
                  <span>3: Operational</span>
                  <span>5: Mission critical</span>
                </div>
              </div>

              {/* Deadline Proximity */}
              <div>
                <label className="block text-xs font-medium text-sand-text mb-1.5">
                  Deadline Proximity (Hours Remaining)
                </label>
                <div className="flex items-center gap-3">
                  <input
                    type="number"
                    min="0"
                    max="168"
                    value={deadlineHours}
                    onChange={e => {
                      setDeadlineHours(Math.max(0, Number(e.target.value)));
                      if (errors.deadlineHours) setErrors(prev => ({ ...prev, deadlineHours: '' }));
                    }}
                    className="w-32 py-1.5 px-3 text-xs bg-sand-surface border border-sand-border rounded-md text-sand-text focus:outline-none focus:border-sand-border-strong tabular-nums"
                  />
                  <span className="text-xs text-sand-text-secondary">
                    hours remaining until expiration
                  </span>
                </div>
                {errors.deadlineHours && (
                  <p className="mt-1 text-[11px] text-rose-500">{errors.deadlineHours}</p>
                )}
              </div>
            </div>

            {/* Actions */}
            <div className="flex flex-wrap items-center justify-between gap-3 pt-3 border-t border-sand-border">
              <button
                type="button"
                onClick={handleResetForm}
                className="px-3.5 py-2 text-xs font-medium rounded-md bg-sand-surface-secondary text-sand-text border border-sand-border hover:bg-sand-muted/40 transition-colors flex items-center gap-1.5"
              >
                <RotateCcw className="w-3.5 h-3.5" />
                Reset Form
              </button>

              <button
                type="submit"
                disabled={isSubmitting}
                className="px-5 py-2 text-xs font-semibold rounded-md bg-sand-accent text-white dark:text-sand-text hover:bg-sand-accent-hover disabled:opacity-50 transition-colors shadow-sm flex items-center gap-2"
              >
                <Send className="w-4 h-4" />
                {isSubmitting ? 'Simulating Dispatch...' : 'Submit Notification'}
              </button>
            </div>
          </form>
        </div>

        {/* Live Score Preview Column */}
        <div className="space-y-4">
          <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle">
            <h3 className="text-xs font-semibold text-sand-text-secondary uppercase tracking-wider mb-3">
              Live Priority Preview
            </h3>

            <div className="p-4 rounded-lg bg-sand-surface-secondary/40 border border-sand-border text-center">
              <span className="text-[11px] font-medium text-sand-text-secondary block mb-1">
                Simulated Priority Score
              </span>
              <div className="text-4xl font-bold text-sand-text tabular-nums my-1">
                {liveScore}
              </div>
              <div className="flex justify-center mt-2">
                <PriorityBadge score={liveScore} />
              </div>
            </div>

            <div className="mt-4 space-y-2 text-xs text-sand-text-secondary">
              <div className="flex justify-between py-1 border-b border-sand-border">
                <span>Urgency component (35%):</span>
                <span className="font-semibold text-sand-text tabular-nums">
                  {Math.round((urgency / 5) * 35)} pts
                </span>
              </div>
              <div className="flex justify-between py-1 border-b border-sand-border">
                <span>Importance component (35%):</span>
                <span className="font-semibold text-sand-text tabular-nums">
                  {Math.round((baseImportance / 5) * 35)} pts
                </span>
              </div>
              <div className="flex justify-between py-1 border-b border-sand-border">
                <span>Deadline proximity (30%):</span>
                <span className="font-semibold text-sand-text tabular-nums">
                  {deadlineHours <= 1 ? 30 : deadlineHours <= 4 ? 26 : deadlineHours <= 12 ? 20 : deadlineHours <= 24 ? 14 : deadlineHours <= 48 ? 8 : 4} pts
                </span>
              </div>
            </div>

            <div className="mt-4 p-3 rounded bg-sand-surface-secondary/50 border border-sand-border text-[11px] text-sand-text-secondary flex items-start gap-2">
              <Info className="w-4 h-4 text-sand-accent flex-shrink-0 mt-0.5" />
              <span>
                <strong>Academic Notice:</strong> This score uses a deterministic demonstration formula clamped to [0, 100]. It does not execute ML inference or server-side predictions.
              </span>
            </div>
          </div>
        </div>
      </div>

      {/* Modal to view submitted notification */}
      {submittedNotification && (
        <NotificationDetailModal
          notification={submittedNotification}
          isOpen={viewDetailModalOpen}
          onClose={() => setViewDetailModalOpen(false)}
          onUpdateStatus={(id, st) => {
            updateStatus(id, st);
            setSubmittedNotification(prev => prev ? { ...prev, status: st } : null);
          }}
        />
      )}
    </div>
  );
};
