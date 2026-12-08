import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  Inbox,
  Layers,
  BarChart3,
  FlaskConical,
  Settings,
  X,
  Radio,
  Send,
  UserCog,
} from 'lucide-react';
import { useNotifications } from '../../state/NotificationProvider';

interface SidebarProps {
  isOpen: boolean;
  onClose: () => void;
}

const NAV_ITEMS = [
  { path: '/', label: 'Priority Inbox', icon: Inbox },
  { path: '/send', label: 'Send Message', icon: Send },
  { path: '/contacts', label: 'Assign Role', icon: UserCog },
  { path: '/queue', label: 'DAA Engine & Queue', icon: Layers },
  { path: '/analytics', label: 'Analytics & Logs', icon: BarChart3 },
  { path: '/benchmark', label: 'Benchmark Lab', icon: FlaskConical },
  { path: '/settings', label: 'Settings', icon: Settings },
];

export const Sidebar: React.FC<SidebarProps> = ({ isOpen, onClose }) => {
  const { sseConnected, stats } = useNotifications();

  return (
    <>
      {isOpen && (
        <div
          className="fixed inset-0 z-40 bg-sand-sidebar/70 backdrop-blur-sm lg:hidden transition-opacity"
          onClick={onClose}
          aria-hidden="true"
        />
      )}

      <aside
        className={`fixed top-0 bottom-0 left-0 z-50 w-60 bg-[#231E1A] dark:bg-[#14110F] text-[#F4EFE7] flex flex-col border-r border-[#3C332B] transition-transform duration-200 ease-in-out lg:translate-x-0 ${
          isOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="h-16 px-5 flex items-center justify-between border-b border-[#3C332B]">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-gradient-to-br from-[#B5895D] to-[#87623E] flex items-center justify-center text-white font-mono text-sm font-bold shadow-sm">
              ID
            </div>
            <div>
              <span className="font-semibold text-sm tracking-tight text-[#FFFBF5] block leading-none">
                IntelliDispatch
              </span>
              <span className="text-[10px] text-[#B5A798] tracking-wider uppercase">
                Priority Workspace
              </span>
            </div>
          </div>

          <button
            onClick={onClose}
            className="p-1 text-[#B5A798] hover:text-[#F4EFE7] rounded-md lg:hidden"
            aria-label="Close navigation"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <nav className="flex-1 px-3 py-4 space-y-1 overflow-y-auto" aria-label="Main Navigation">
          {NAV_ITEMS.map(item => {
            const Icon = item.icon;
            const showBadge = item.path === '/' && stats.visibleCount > 0;
            return (
              <NavLink
                key={item.path}
                to={item.path}
                end={item.path === '/'}
                onClick={() => onClose()}
                className={({ isActive }) =>
                  `flex items-center justify-between gap-2 px-3 py-2.5 text-xs font-medium rounded-lg transition-all ${
                    isActive
                      ? 'bg-[#98724F]/25 text-[#FFFBF5] border border-[#B5895D]/40 font-semibold shadow-sm'
                      : 'text-[#B5A798] hover:text-[#FFFBF5] hover:bg-white/5 border border-transparent'
                  }`
                }
              >
                <span className="flex items-center gap-3">
                  <Icon className="w-4 h-4 flex-shrink-0" />
                  <span>{item.label}</span>
                </span>
                {showBadge && (
                  <span className="px-1.5 py-0.5 rounded-full text-[10px] font-bold bg-[#B5895D] text-white tabular-nums">
                    {stats.visibleCount}
                  </span>
                )}
              </NavLink>
            );
          })}
        </nav>

        <div className="p-3 border-t border-[#3C332B] bg-[#1B1714]">
          <div className="p-2.5 rounded-lg bg-white/[0.03] border border-[#3C332B] text-xs">
            <div className="flex items-center justify-between mb-1">
              <span className="text-[10px] uppercase tracking-wider text-[#B5A798] font-medium">
                Real-Time Stream
              </span>
              <span
                className={`inline-flex items-center gap-1 text-[10px] font-semibold ${
                  sseConnected ? 'text-emerald-400' : 'text-amber-300'
                }`}
              >
                <Radio className={`w-2.5 h-2.5 ${sseConnected ? 'animate-pulse' : ''}`} />
                {sseConnected ? 'Live' : 'Syncing'}
              </span>
            </div>
            <p className="text-[11px] text-[#E6DDD2] font-medium">
              Auto-Queue &amp; Dispatch Active
            </p>
          </div>
        </div>
      </aside>
    </>
  );
};
