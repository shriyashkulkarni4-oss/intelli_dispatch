import React from 'react';
import { useLocation } from 'react-router-dom';
import { Menu, Sun, Moon, LogOut } from 'lucide-react';
import { useTheme } from '../../state/ThemeProvider';
import { useAuth } from '../../state/AuthProvider';
import { useNotifications } from '../../state/NotificationProvider';
import { AvailabilityMode } from '../../types/notification';
import { AVAILABILITY_OPTIONS } from '../../utils/platformMeta';

interface TopNavbarProps {
  onOpenMobileMenu: () => void;
}

const ROUTE_TITLES: Record<string, { title: string; subtitle: string }> = {
  '/': {
    title: 'Priority Inbox',
    subtitle: 'Real-time cross-platform messages ranked by urgency, deadline, sender & availability',
  },
  '/send': {
    title: 'Send Message',
    subtitle: 'Choose a platform app, pick a registered contact, and send live messages rated by AI',
  },
  '/contacts': {
    title: 'Assign Role',
    subtitle: 'Manage logged-in contacts and assign sender roles to boost or tune priority ranking',
  },
  '/queue': {
    title: 'DAA Engine & Queue',
    subtitle: 'Scheduling structures (Binary Heap, Sorted List, FIFO) & worker pool',
  },
  '/analytics': {
    title: 'Analytics & Logs',
    subtitle: 'Throughput metrics, platform insights & Huffman log compression',
  },
  '/benchmark': {
    title: 'Benchmark Lab',
    subtitle: 'Run pure-Java DAA performance benchmarks across Units I–V',
  },
  '/settings': {
    title: 'Settings',
    subtitle: 'Availability thresholds, platform weightages, AI/Firebase & appearance',
  },
};

export const TopNavbar: React.FC<TopNavbarProps> = ({ onOpenMobileMenu }) => {
  const { pathname } = useLocation();
  const { theme, toggleTheme } = useTheme();
  const { user, logout } = useAuth();
  const { availability, updateAvailability } = useNotifications();

  const currentRouteInfo = ROUTE_TITLES[pathname] || {
    title: 'IntelliDispatch',
    subtitle: 'Priority Workspace',
  };

  return (
    <header className="h-16 px-4 sm:px-6 bg-sand-surface/95 backdrop-blur-md border-b border-sand-border flex items-center justify-between sticky top-0 z-30 transition-colors gap-3">
      <div className="flex items-center gap-3 min-w-0">
        <button
          onClick={onOpenMobileMenu}
          className="p-1.5 rounded-md text-sand-text-secondary hover:text-sand-text hover:bg-sand-surface-secondary lg:hidden transition-colors"
          aria-label="Open navigation menu"
        >
          <Menu className="w-5 h-5" />
        </button>

        <div className="min-w-0">
          <h1 className="text-base sm:text-lg font-semibold text-sand-text leading-tight truncate">
            {currentRouteInfo.title}
          </h1>
          <p className="text-[11px] text-sand-text-secondary hidden xl:block truncate">
            {currentRouteInfo.subtitle}
          </p>
        </div>
      </div>

      <div className="flex items-center gap-2.5 flex-shrink-0">
        {/* Segmented Availability Switcher (Desktop) */}
        <div
          className="hidden md:flex items-center gap-1 p-1 rounded-lg bg-sand-surface-secondary border border-sand-border"
          role="group"
          aria-label="User availability mode"
        >
          {AVAILABILITY_OPTIONS.map(opt => {
            const active = (availability?.mode || 'AVAILABLE') === opt.mode;
            const shortLabel =
              opt.mode === 'FOCUS_MODE' ? 'Focus' : opt.mode === 'DND' ? 'DND' : opt.label;
            return (
              <button
                key={opt.mode}
                type="button"
                onClick={() => updateAvailability({ mode: opt.mode })}
                title={opt.description}
                className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md text-[11px] font-semibold transition-all ${
                  active
                    ? 'bg-sand-surface text-sand-text shadow-sm border border-sand-border'
                    : 'text-sand-text-secondary hover:text-sand-text border border-transparent'
                }`}
              >
                <span className={`w-1.5 h-1.5 rounded-full ${opt.dotClass}`} />
                <span>{shortLabel}</span>
              </button>
            );
          })}
        </div>

        {/* Compact Mobile Availability Dropdown */}
        <select
          aria-label="Availability mode"
          value={availability?.mode || 'AVAILABLE'}
          onChange={e => updateAvailability({ mode: e.target.value as AvailabilityMode })}
          className="md:hidden px-2 py-1.5 rounded-lg bg-sand-surface-secondary border border-sand-border text-xs font-semibold text-sand-text"
        >
          {AVAILABILITY_OPTIONS.map(opt => (
            <option key={opt.mode} value={opt.mode}>
              {opt.label}
            </option>
          ))}
        </select>

        <button
          onClick={toggleTheme}
          className="p-2 rounded-lg text-sand-text-secondary hover:text-sand-text hover:bg-sand-surface-secondary border border-sand-border transition-colors"
          aria-label={`Switch to ${theme === 'light' ? 'dark' : 'light'} theme`}
          title={`Switch to ${theme === 'light' ? 'dark' : 'light'} theme`}
        >
          {theme === 'light' ? (
            <Moon className="w-4 h-4" />
          ) : (
            <Sun className="w-4 h-4 text-amber-300" />
          )}
        </button>

        {/* Signed-in User & Sign Out */}
        <div className="flex items-center gap-2 pl-2 border-l border-sand-border">
          <div className="w-7 h-7 rounded-full bg-sand-accent text-white flex items-center justify-center font-semibold text-[11px] shadow-sm">
            {(user?.name || 'U').slice(0, 2).toUpperCase()}
          </div>
          <span className="hidden lg:inline text-xs font-medium text-sand-text">
            {user?.name || 'User'}
          </span>
          <button
            onClick={logout}
            className="p-1.5 rounded-lg text-sand-text-secondary hover:text-rose-600 hover:bg-sand-surface-secondary border border-transparent hover:border-sand-border transition-colors"
            title="Sign out"
            aria-label="Sign out"
          >
            <LogOut className="w-4 h-4" />
          </button>
        </div>
      </div>
    </header>
  );
};
