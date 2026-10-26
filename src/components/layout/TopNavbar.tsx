import React from 'react';
import { useLocation } from 'react-router-dom';
import { Menu, Sun, Moon, Database } from 'lucide-react';
import { useTheme } from '../../state/ThemeProvider';

interface TopNavbarProps {
  onOpenMobileMenu: () => void;
}

const ROUTE_TITLES: Record<string, { title: string; subtitle: string }> = {
  '/': { title: 'Overview', subtitle: 'Operations and dispatch metrics' },
  '/notifications': { title: 'Notifications', subtitle: 'Record inspection and management' },
  '/submit': { title: 'Submit Notification', subtitle: 'Priority dispatch ingestion form' },
  '/queue': { title: 'Queue Monitor', subtitle: 'Dispatch buffer and strategy preview' },
  '/analytics': { title: 'Analytics', subtitle: 'Workload distribution insights' },
  '/benchmark': { title: 'Benchmark Lab', subtitle: 'Algorithmic experiment configurations' },
  '/settings': { title: 'Settings', subtitle: 'Interface preferences and dataset controls' },
};

export const TopNavbar: React.FC<TopNavbarProps> = ({ onOpenMobileMenu }) => {
  const { pathname } = useLocation();
  const { theme, toggleTheme } = useTheme();

  const currentRouteInfo = ROUTE_TITLES[pathname] || {
    title: 'IntelliDispatch',
    subtitle: 'Priority Dispatch Engine'
  };

  return (
    <header className="h-16 px-4 sm:px-6 bg-sand-surface border-b border-sand-border flex items-center justify-between sticky top-0 z-30 transition-colors">
      {/* Left: Mobile trigger and Title */}
      <div className="flex items-center gap-3">
        <button
          onClick={onOpenMobileMenu}
          className="p-1.5 rounded-md text-sand-text-secondary hover:text-sand-text hover:bg-sand-surface-secondary lg:hidden transition-colors"
          aria-label="Open navigation menu"
        >
          <Menu className="w-5 h-5" />
        </button>

        <div>
          <h1 className="text-base sm:text-lg font-semibold text-sand-text leading-tight">
            {currentRouteInfo.title}
          </h1>
          <p className="text-[11px] text-sand-text-secondary hidden sm:block">
            {currentRouteInfo.subtitle}
          </p>
        </div>
      </div>

      {/* Right: Demo indicator, Theme Toggle, Profile */}
      <div className="flex items-center gap-2.5 sm:gap-4">
        {/* Compact Demo Mode Badge */}
        <div className="flex items-center gap-1.5 px-2.5 py-1 rounded bg-[#F5EBDD] dark:bg-[#3B2F1F] text-[#946A2D] dark:text-[#E5B674] border border-[#E3CFB8] dark:border-[#5E472B] text-xs font-medium">
          <Database className="w-3.5 h-3.5 flex-shrink-0" />
          <span className="hidden md:inline">Demo Mode:</span>
          <span>Synthetic Data</span>
        </div>

        {/* Theme Toggle */}
        <button
          onClick={toggleTheme}
          className="p-2 rounded-md text-sand-text-secondary hover:text-sand-text hover:bg-sand-surface-secondary border border-sand-border transition-colors"
          aria-label={`Switch to ${theme === 'light' ? 'dark' : 'light'} theme`}
          title={`Switch to ${theme === 'light' ? 'dark' : 'light'} theme`}
        >
          {theme === 'light' ? (
            <Moon className="w-4 h-4" />
          ) : (
            <Sun className="w-4 h-4 text-amber-300" />
          )}
        </button>

        {/* Small User Placeholder */}
        <div className="flex items-center gap-2 pl-2 border-l border-sand-border">
          <div className="w-7 h-7 rounded-full bg-sand-accent text-white dark:text-sand-text flex items-center justify-center font-semibold text-xs shadow-sm">
            OP
          </div>
          <div className="hidden xl:block text-left">
            <span className="text-xs font-medium text-sand-text block leading-none">
              Ops Demo
            </span>
            <span className="text-[10px] text-sand-text-secondary">
              DAA Project Evaluator
            </span>
          </div>
        </div>
      </div>
    </header>
  );
};
