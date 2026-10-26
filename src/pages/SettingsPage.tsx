import React, { useState } from 'react';
import {
  Sun,
  Moon,
  RotateCcw,
  Sliders,
  Info,
  CheckCircle2,
  Shield,
  Layers,
  FileCode2
} from 'lucide-react';
import { useTheme } from '../state/ThemeProvider';
import { useNotifications } from '../state/NotificationProvider';
import { ConfirmResetModal } from '../components/dialogs/ConfirmResetModal';

export const SettingsPage: React.FC = () => {
  const { theme, setTheme } = useTheme();
  const { tablePageSize, setTablePageSize, resetDemoData, notifications } = useNotifications();

  const [resetModalOpen, setResetModalOpen] = useState(false);
  const [resetSuccessMessage, setResetSuccessMessage] = useState(false);

  const handleConfirmReset = () => {
    resetDemoData();
    setResetSuccessMessage(true);
    setTimeout(() => {
      setResetSuccessMessage(false);
    }, 4000);
  };

  return (
    <div className="space-y-6 max-w-4xl">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-2 border-b border-sand-border">
        <div>
          <h2 className="text-xl sm:text-2xl font-bold text-sand-text">
            Settings & Preferences
          </h2>
          <p className="text-xs sm:text-sm text-sand-text-secondary mt-1">
            Configure display themes, table sizing, and manage the demonstration dataset.
          </p>
        </div>
      </div>

      {resetSuccessMessage && (
        <div className="p-3.5 rounded-lg bg-status-success-bg text-status-success-text border border-current/20 text-xs flex items-center gap-2.5 animate-in fade-in duration-200">
          <CheckCircle2 className="w-4 h-4 flex-shrink-0" />
          <span>
            Demo dataset restored successfully! All 25 original synthetic notifications have been reloaded.
          </span>
        </div>
      )}

      {/* 1. Appearance / Theme */}
      <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle space-y-4">
        <div>
          <h3 className="text-sm font-semibold text-sand-text">
            Appearance & Color Scheme
          </h3>
          <p className="text-xs text-sand-text-secondary">
            Select between the calibrated Sand & Espresso light palette and high-contrast dark palette.
          </p>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-1">
          {/* Light Theme Card */}
          <button
            type="button"
            onClick={() => setTheme('light')}
            className={`p-4 rounded-lg border text-left transition-all ${
              theme === 'light'
                ? 'border-sand-accent ring-2 ring-sand-accent/20 bg-sand-accent-soft/20'
                : 'border-sand-border bg-sand-surface hover:border-sand-border-strong'
            }`}
          >
            <div className="flex items-center justify-between mb-2">
              <span className="text-xs font-semibold text-sand-text flex items-center gap-2">
                <Sun className="w-4 h-4 text-amber-600" />
                Sand & Espresso (Light)
              </span>
              {theme === 'light' && (
                <span className="text-[10px] font-bold text-sand-accent uppercase tracking-wider">
                  Active
                </span>
              )}
            </div>
            <p className="text-[11px] text-sand-text-secondary mb-3 leading-relaxed">
              Warm parchment background (#F4EFE7) with espresso text (#352E29) and bronze accents.
            </p>
            <div className="flex items-center gap-1.5">
              <div className="w-6 h-4 rounded bg-[#F4EFE7] border border-[#E5DCD0]" />
              <div className="w-6 h-4 rounded bg-[#FFFCF7] border border-[#E5DCD0]" />
              <div className="w-6 h-4 rounded bg-[#352E29]" />
              <div className="w-6 h-4 rounded bg-[#98724F]" />
            </div>
          </button>

          {/* Dark Theme Card */}
          <button
            type="button"
            onClick={() => setTheme('dark')}
            className={`p-4 rounded-lg border text-left transition-all ${
              theme === 'dark'
                ? 'border-sand-accent ring-2 ring-sand-accent/20 bg-sand-accent-soft/20'
                : 'border-sand-border bg-sand-surface hover:border-sand-border-strong'
            }`}
          >
            <div className="flex items-center justify-between mb-2">
              <span className="text-xs font-semibold text-sand-text flex items-center gap-2">
                <Moon className="w-4 h-4 text-indigo-300" />
                Espresso Charcoal (Dark)
              </span>
              {theme === 'dark' && (
                <span className="text-[10px] font-bold text-sand-accent uppercase tracking-wider">
                  Active
                </span>
              )}
            </div>
            <p className="text-[11px] text-sand-text-secondary mb-3 leading-relaxed">
              Deep roasted charcoal (#211D1A) with sand text (#F4EFE7) and warm ochre accents (#C3A17D).
            </p>
            <div className="flex items-center gap-1.5">
              <div className="w-6 h-4 rounded bg-[#211D1A] border border-[#4A4037]" />
              <div className="w-6 h-4 rounded bg-[#2D2722] border border-[#4A4037]" />
              <div className="w-6 h-4 rounded bg-[#181512]" />
              <div className="w-6 h-4 rounded bg-[#C3A17D]" />
            </div>
          </button>
        </div>
      </div>

      {/* 2. Display Preferences */}
      <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle space-y-4">
        <div>
          <h3 className="text-sm font-semibold text-sand-text">
            Display & Table Preferences
          </h3>
          <p className="text-xs text-sand-text-secondary">
            Manage table pagination and viewport density.
          </p>
        </div>

        <div className="pt-2 border-t border-sand-border flex flex-col sm:flex-row sm:items-center justify-between gap-3 text-xs">
          <div>
            <span className="font-medium text-sand-text block">
              Default Records Per Page
            </span>
            <span className="text-sand-text-secondary text-[11px]">
              Sets the pagination size for Notifications and Queue monitor tables.
            </span>
          </div>

          <div className="flex items-center gap-2">
            {[5, 10, 20, 50].map(size => (
              <button
                key={size}
                type="button"
                onClick={() => setTablePageSize(size)}
                className={`px-3 py-1.5 rounded-md border font-medium transition-colors ${
                  tablePageSize === size
                    ? 'bg-sand-accent text-white dark:text-sand-text border-sand-accent font-semibold'
                    : 'bg-sand-surface border-sand-border text-sand-text-secondary hover:text-sand-text'
                }`}
              >
                {size}
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* 3. Demo Dataset Controls */}
      <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle space-y-4">
        <div>
          <h3 className="text-sm font-semibold text-sand-text">
            Demo Dataset Management
          </h3>
          <p className="text-xs text-sand-text-secondary">
            Current dataset contains <strong className="text-sand-text">{notifications.length}</strong> items in client storage.
          </p>
        </div>

        <div className="pt-2 border-t border-sand-border flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="text-xs">
            <span className="font-medium text-sand-text block">
              Reset Demo Dataset
            </span>
            <span className="text-sand-text-secondary text-[11px]">
              Restores initial 25 synthetic notifications and clears temporary changes.
            </span>
          </div>

          <button
            type="button"
            onClick={() => setResetModalOpen(true)}
            className="px-3.5 py-2 text-xs font-medium rounded-md bg-sand-surface-secondary text-sand-text border border-sand-border hover:bg-sand-muted/40 transition-colors flex items-center gap-2 self-start sm:self-auto"
          >
            <RotateCcw className="w-3.5 h-3.5 text-sand-accent" />
            Reset to Default Sample Data
          </button>
        </div>
      </div>

      {/* 4. About IntelliDispatch */}
      <div className="bg-sand-surface border border-sand-border rounded-lg p-5 shadow-subtle space-y-4">
        <div className="flex items-center gap-2">
          <Info className="w-4 h-4 text-sand-accent" />
          <h3 className="text-sm font-semibold text-sand-text">
            About IntelliDispatch
          </h3>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs pt-1 border-t border-sand-border">
          <div className="p-3 rounded bg-sand-surface-secondary/40 border border-sand-border">
            <span className="text-sand-text-secondary block text-[11px]">Product Name</span>
            <span className="font-semibold text-sand-text">IntelliDispatch</span>
          </div>

          <div className="p-3 rounded bg-sand-surface-secondary/40 border border-sand-border">
            <span className="text-sand-text-secondary block text-[11px]">Project Domain</span>
            <span className="font-semibold text-sand-text">DAA Academic Coursework (Algorithms)</span>
          </div>

          <div className="p-3 rounded bg-sand-surface-secondary/40 border border-sand-border">
            <span className="text-sand-text-secondary block text-[11px]">Current Development Phase</span>
            <span className="font-semibold text-sand-text">Phase 1: Professional Frontend & State</span>
          </div>

          <div className="p-3 rounded bg-sand-surface-secondary/40 border border-sand-border">
            <span className="text-sand-text-secondary block text-[11px]">Operating Mode</span>
            <span className="font-semibold text-sand-text">Client-Side Demo (Deterministic Mocks)</span>
          </div>
        </div>

        <p className="text-xs text-sand-text-secondary leading-relaxed bg-sand-surface-secondary/20 p-3 rounded border border-sand-border">
          <strong>Architecture Note:</strong> IntelliDispatch Phase 1 intentionally excludes external API servers, ML model inference, database persistence, and native DAA scheduling engines. All priority scores and queue rankings use deterministic client-side models designed for academic presentation. Phase 2 will integrate the Java Spring Boot dispatch engine and Kafka message queues.
        </p>
      </div>

      {/* Confirmation Modal */}
      <ConfirmResetModal
        isOpen={resetModalOpen}
        onClose={() => setResetModalOpen(false)}
        onConfirm={handleConfirmReset}
      />
    </div>
  );
};
