import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard,
  Bell,
  PlusCircle,
  Layers,
  BarChart3,
  FlaskConical,
  Settings,
  X,
  Radio
} from 'lucide-react';

interface SidebarProps {
  isOpen: boolean;
  onClose: () => void;
}

const NAV_ITEMS = [
  { path: '/', label: 'Overview', icon: LayoutDashboard },
  { path: '/notifications', label: 'Notifications', icon: Bell },
  { path: '/submit', label: 'Submit Notification', icon: PlusCircle },
  { path: '/queue', label: 'Queue Monitor', icon: Layers },
  { path: '/analytics', label: 'Analytics', icon: BarChart3 },
  { path: '/benchmark', label: 'Benchmark Lab', icon: FlaskConical },
  { path: '/settings', label: 'Settings', icon: Settings },
];

export const Sidebar: React.FC<SidebarProps> = ({ isOpen, onClose }) => {
  return (
    <>
      {/* Mobile Backdrop */}
      {isOpen && (
        <div
          className="fixed inset-0 z-40 bg-sand-sidebar/70 backdrop-blur-sm lg:hidden transition-opacity"
          onClick={onClose}
          aria-hidden="true"
        />
      )}

      {/* Sidebar Container */}
      <aside
        className={`fixed top-0 bottom-0 left-0 z-50 w-60 bg-[#352E29] dark:bg-[#181512] text-[#F4EFE7] flex flex-col border-r border-[#4A4037] transition-transform duration-200 ease-in-out lg:translate-x-0 ${
          isOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        {/* Brand Header */}
        <div className="h-16 px-5 flex items-center justify-between border-b border-[#4A4037]">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-lg bg-[#98724F] dark:bg-[#C3A17D] flex items-center justify-center text-white dark:text-[#181512] font-bold shadow-sm">
              <span className="font-mono text-sm tracking-tighter">ID</span>
            </div>
            <div>
              <span className="font-semibold text-sm tracking-tight text-[#F4EFE7] block leading-none">
                IntelliDispatch
              </span>
              <span className="text-[10px] text-[#C1B4A5] tracking-wider uppercase">
                Priority Dispatch
              </span>
            </div>
          </div>

          <button
            onClick={onClose}
            className="p-1 text-[#C1B4A5] hover:text-[#F4EFE7] rounded-md lg:hidden"
            aria-label="Close navigation"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Navigation Links */}
        <nav className="flex-1 px-3 py-4 space-y-1 overflow-y-auto" aria-label="Main Navigation">
          {NAV_ITEMS.map(item => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.path}
                to={item.path}
                end={item.path === '/'}
                onClick={() => onClose()}
                className={({ isActive }) =>
                  `flex items-center gap-3 px-3 py-2 text-xs font-medium rounded-md transition-colors ${
                    isActive
                      ? 'bg-[#98724F]/25 text-[#F4EFE7] border border-[#98724F]/40 font-semibold'
                      : 'text-[#C1B4A5] hover:text-[#F4EFE7] hover:bg-white/5'
                  }`
                }
              >
                <Icon className="w-4 h-4 flex-shrink-0" />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
        </nav>

        {/* Operational Status Footer */}
        <div className="p-3 border-t border-[#4A4037] bg-[#27221E] dark:bg-[#12100E]">
          <div className="p-2.5 rounded-md bg-[#352E29]/70 border border-[#4A4037] text-xs">
            <div className="flex items-center justify-between mb-1">
              <span className="text-[10px] uppercase tracking-wider text-[#C1B4A5] font-medium">
                System Status
              </span>
              <span className="inline-flex items-center gap-1 text-[10px] text-[#7BC99A] font-semibold">
                <Radio className="w-2.5 h-2.5 animate-pulse" />
                Live Demo
              </span>
            </div>
            <p className="text-[11px] text-[#F4EFE7] font-medium">
              Phase 1: Local Client
            </p>
            <p className="text-[10px] text-[#C1B4A5] mt-0.5">
              DAA Academic Demonstration
            </p>
          </div>
        </div>
      </aside>
    </>
  );
};
