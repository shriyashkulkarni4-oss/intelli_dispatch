import React, { useEffect } from 'react';
import { AlertCircle, RotateCcw, X } from 'lucide-react';

interface ConfirmResetModalProps {
  isOpen: boolean;
  onClose: () => void;
  onConfirm: () => void;
}

export const ConfirmResetModal: React.FC<ConfirmResetModalProps> = ({
  isOpen,
  onClose,
  onConfirm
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

  if (!isOpen) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-sand-sidebar/60 backdrop-blur-[2px]"
      role="alertdialog"
      aria-modal="true"
      aria-labelledby="reset-modal-title"
      aria-describedby="reset-modal-desc"
      onClick={onClose}
    >
      <div
        className="bg-sand-surface border border-sand-border rounded-xl shadow-modal w-full max-w-md p-6 text-sand-text animate-in fade-in zoom-in-95 duration-150"
        onClick={e => e.stopPropagation()}
      >
        <div className="flex items-start justify-between">
          <div className="flex items-center gap-3">
            <div className="p-2.5 rounded-full bg-status-pending-bg text-status-pending-text flex-shrink-0">
              <RotateCcw className="w-5 h-5" />
            </div>
            <div>
              <h3 id="reset-modal-title" className="text-base font-semibold text-sand-text">
                Reset Demo Data?
              </h3>
              <p className="text-xs text-sand-text-secondary mt-0.5">
                DAA Project Sample Dataset
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1 text-sand-text-secondary hover:text-sand-text rounded-md hover:bg-sand-muted/30 transition-colors"
            aria-label="Close"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div id="reset-modal-desc" className="mt-4 text-xs text-sand-text-secondary leading-relaxed bg-sand-surface-secondary/40 p-3.5 rounded-lg border border-sand-border">
          <div className="flex items-start gap-2">
            <AlertCircle className="w-4 h-4 text-status-pending-text flex-shrink-0 mt-0.5" />
            <span>
              This action will reset client-side records back to the original 25 synthetic notifications. Any newly created notifications or status edits will be cleared.
            </span>
          </div>
        </div>

        <div className="mt-6 flex items-center justify-end gap-3">
          <button
            onClick={onClose}
            className="px-3.5 py-1.5 text-xs font-medium rounded-md bg-sand-surface-secondary text-sand-text border border-sand-border hover:bg-sand-muted/40 transition-colors"
          >
            Cancel
          </button>
          <button
            onClick={() => {
              onConfirm();
              onClose();
            }}
            className="px-4 py-1.5 text-xs font-medium rounded-md bg-[#A84D46] hover:bg-[#923E37] text-white transition-colors shadow-sm flex items-center gap-1.5"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            Confirm Reset
          </button>
        </div>
      </div>
    </div>
  );
};
