import React from 'react';
import { Clock, Moon, Sparkles, Sun } from 'lucide-react';
import { useTheme } from '../../state/ThemeProvider';
import { PlatformLogo } from '../icons/PlatformLogos';

interface AuthShellProps {
  children: React.ReactNode;
}

export const AuthShell: React.FC<AuthShellProps> = ({ children }) => {
  const { theme, toggleTheme } = useTheme();

  return (
    <div className="min-h-screen bg-sand-bg text-sand-text flex flex-col lg:flex-row">
      {/* Left Showcase Panel */}
      <div className="lg:w-[54%] bg-[#2A241F] text-[#F4EFE7] p-8 sm:p-12 lg:p-14 flex flex-col justify-between relative overflow-hidden border-b lg:border-b-0 lg:border-r border-[#4A4037]">
        <div
          className="pointer-events-none absolute -top-24 -left-24 w-96 h-96 rounded-full opacity-20 blur-3xl"
          style={{ background: 'radial-gradient(circle, #CFA16E 0%, transparent 70%)' }}
        />

        <div className="relative z-10 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-[#98724F] flex items-center justify-center text-white font-mono font-bold text-base shadow-md">
              ID
            </div>
            <div>
              <span className="font-bold text-base tracking-tight block leading-none">
                IntelliDispatch
              </span>
              <span className="text-[11px] text-[#C1B4A5] uppercase tracking-wider">
                End-to-End Priority Hub
              </span>
            </div>
          </div>

          <span className="hidden sm:inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-[11px] font-medium bg-white/5 border border-white/10 text-[#E5D7C6]">
            <Sparkles className="w-3 h-3 text-[#CFA16E]" />
            Firebase Auth + AI + DAA
          </span>
        </div>

        <div className="relative z-10 my-10 space-y-6">
          <div className="space-y-3 max-w-xl">
            <h1 className="text-2xl sm:text-4xl font-bold tracking-tight leading-tight text-[#FFFBF5]">
              One Workspace to Receive, Prioritize, Assign Roles &amp; Message Across Apps.
            </h1>
            <p className="text-sm text-[#C9BCAD] leading-relaxed">
              Sign in or create an account to manage your{' '}
              <strong className="text-[#F4EFE7]">Priority Inbox</strong>, assign roles to contacts,
              customize platform weights, and send cross-platform messages in real time.
            </p>
          </div>

          <div className="rounded-xl bg-[#1D1815]/90 border border-[#4A4037] p-4 space-y-2.5 shadow-xl max-w-xl">
            <div className="flex items-center justify-between text-[11px] text-[#C1B4A5] pb-2 border-b border-[#3A322B]">
              <span className="font-semibold uppercase tracking-wider">
                Unified Priority Preview · Focus Mode Active
              </span>
              <span className="text-[#7BC99A] font-medium">Live Sync</span>
            </div>

            <div className="p-2.5 rounded-lg bg-[#2A241F] border border-[#4A4037] flex items-center justify-between gap-3">
              <div className="flex items-center gap-2.5 min-w-0">
                <PlatformLogo platform="gmail" className="w-6 h-6 flex-shrink-0" />
                <div className="min-w-0">
                  <div className="flex items-center gap-2 text-xs">
                    <span className="font-mono font-bold text-[#CFA16E]">#1</span>
                    <span className="font-semibold text-[#FFFBF5] truncate">
                      Prof. Sharma (Assigned: Professor)
                    </span>
                  </div>
                  <p className="text-xs text-[#D5C9BA] truncate">
                    Submit DAA final viva slides within 1 hour.
                  </p>
                </div>
              </div>
              <div className="text-right flex-shrink-0">
                <span className="inline-block px-2 py-0.5 rounded text-xs font-bold bg-[#F5E7E4]/15 text-[#F29D96] border border-[#F29D96]/30 tabular-nums">
                  100
                </span>
                <span className="block text-[10px] text-[#C1B4A5] mt-0.5 flex items-center justify-end gap-1">
                  <Clock className="w-2.5 h-2.5" /> 1h left
                </span>
              </div>
            </div>

            <div className="p-2.5 rounded-lg bg-[#2A241F] border border-[#4A4037] flex items-center justify-between gap-3">
              <div className="flex items-center gap-2.5 min-w-0">
                <PlatformLogo platform="whatsapp" className="w-6 h-6 flex-shrink-0" />
                <div className="min-w-0">
                  <div className="flex items-center gap-2 text-xs">
                    <span className="font-mono font-bold text-[#CFA16E]">#2</span>
                    <span className="font-semibold text-[#FFFBF5] truncate">
                      Mom (Assigned: Family)
                    </span>
                  </div>
                  <p className="text-xs text-[#D5C9BA] truncate">
                    Call me when your lab finishes today.
                  </p>
                </div>
              </div>
              <div className="text-right flex-shrink-0">
                <span className="inline-block px-2 py-0.5 rounded text-xs font-bold bg-[#F5EBDD]/15 text-[#E5B674] border border-[#E5B674]/30 tabular-nums">
                  84
                </span>
                <span className="block text-[10px] text-[#C1B4A5] mt-0.5 flex items-center justify-end gap-1">
                  <Clock className="w-2.5 h-2.5" /> 6h left
                </span>
              </div>
            </div>
          </div>
        </div>

        <div className="relative z-10 flex flex-wrap items-center gap-3">
          {['whatsapp', 'telegram', 'gmail', 'instagram', 'linkedin', 'github', 'x'].map(p => (
            <div
              key={p}
              className="w-8 h-8 rounded-lg bg-white/10 border border-white/15 flex items-center justify-center"
              title={p}
            >
              <PlatformLogo platform={p} className="w-5 h-5" />
            </div>
          ))}
        </div>
      </div>

      {/* Right Auth Form Panel */}
      <div className="flex-1 flex flex-col justify-between p-6 sm:p-10 lg:p-14 relative">
        <div className="flex items-center justify-end">
          <button
            type="button"
            onClick={toggleTheme}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium bg-sand-surface border border-sand-border text-sand-text-secondary hover:text-sand-text transition-colors"
          >
            {theme === 'light' ? (
              <>
                <Moon className="w-3.5 h-3.5" /> Dark Mode
              </>
            ) : (
              <>
                <Sun className="w-3.5 h-3.5 text-amber-300" /> Light Mode
              </>
            )}
          </button>
        </div>

        {children}

        <p className="text-center text-[11px] text-sand-text-secondary">
          Open another tab to sign in as a second user and message live via{' '}
          <strong>Send Message</strong>.
        </p>
      </div>
    </div>
  );
};
