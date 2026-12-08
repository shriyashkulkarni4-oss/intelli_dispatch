import { AvailabilityMode } from '../types/notification';

export interface PlatformMeta {
  id: string;
  label: string;
  shortLabel: string;
  badgeClasses: string;
  dotClass: string;
  accentHex: string;
}

export const PLATFORM_META: Record<string, PlatformMeta> = {
  whatsapp: {
    id: 'whatsapp',
    label: 'WhatsApp',
    shortLabel: 'WA',
    badgeClasses:
      'bg-emerald-500/12 text-emerald-800 dark:text-emerald-300 border-emerald-500/30',
    dotClass: 'bg-emerald-500',
    accentHex: '#10B981',
  },
  telegram: {
    id: 'telegram',
    label: 'Telegram',
    shortLabel: 'TG',
    badgeClasses:
      'bg-sky-500/12 text-sky-800 dark:text-sky-300 border-sky-500/30',
    dotClass: 'bg-sky-500',
    accentHex: '#0EA5E9',
  },
  gmail: {
    id: 'gmail',
    label: 'Gmail / Mail',
    shortLabel: 'Mail',
    badgeClasses:
      'bg-rose-500/12 text-rose-800 dark:text-rose-300 border-rose-500/30',
    dotClass: 'bg-rose-500',
    accentHex: '#F43F5E',
  },
  github: {
    id: 'github',
    label: 'GitHub',
    shortLabel: 'GH',
    badgeClasses:
      'bg-stone-500/12 text-stone-800 dark:text-stone-300 border-stone-500/30',
    dotClass: 'bg-stone-600 dark:bg-stone-300',
    accentHex: '#57534E',
  },
  instagram: {
    id: 'instagram',
    label: 'Instagram',
    shortLabel: 'IG',
    badgeClasses:
      'bg-fuchsia-500/12 text-fuchsia-800 dark:text-fuchsia-300 border-fuchsia-500/30',
    dotClass: 'bg-fuchsia-500',
    accentHex: '#D946EF',
  },
  linkedin: {
    id: 'linkedin',
    label: 'LinkedIn',
    shortLabel: 'IN',
    badgeClasses:
      'bg-blue-600/12 text-blue-800 dark:text-blue-300 border-blue-600/30',
    dotClass: 'bg-blue-600',
    accentHex: '#0A66C2',
  },
  x: {
    id: 'x',
    label: 'X (Twitter)',
    shortLabel: 'X',
    badgeClasses:
      'bg-slate-500/12 text-slate-800 dark:text-slate-300 border-slate-500/30',
    dotClass: 'bg-slate-700 dark:bg-slate-300',
    accentHex: '#475569',
  },
};

export function getPlatformMeta(platform: string): PlatformMeta {
  const key = (platform || '').toLowerCase();
  return (
    PLATFORM_META[key] || {
      id: key || 'manual',
      label: platform || 'Direct',
      shortLabel: (platform || 'APP').slice(0, 3).toUpperCase(),
      badgeClasses:
        'bg-sand-surface-secondary text-sand-text border-sand-border',
      dotClass: 'bg-sand-accent',
      accentHex: '#98724F',
    }
  );
}

export interface AvailabilityOption {
  mode: AvailabilityMode;
  label: string;
  description: string;
  pillClasses: string;
  dotClass: string;
}

export const AVAILABILITY_OPTIONS: AvailabilityOption[] = [
  {
    mode: 'AVAILABLE',
    label: 'Available',
    description: 'All notifications ranked by priority, sender & deadline.',
    pillClasses:
      'bg-emerald-500/12 text-emerald-800 dark:text-emerald-300 border-emerald-500/30',
    dotClass: 'bg-emerald-500',
  },
  {
    mode: 'BUSY',
    label: 'Busy',
    description: 'Boosts tight deadlines (<= 4h) and high urgency messages.',
    pillClasses:
      'bg-amber-500/12 text-amber-800 dark:text-amber-300 border-amber-500/30',
    dotClass: 'bg-amber-500',
  },
  {
    mode: 'FOCUS_MODE',
    label: 'Focus Mode',
    description: 'Holds low-priority alerts below threshold; lets VIPs & urgent tasks through.',
    pillClasses:
      'bg-indigo-500/12 text-indigo-800 dark:text-indigo-300 border-indigo-500/30',
    dotClass: 'bg-indigo-500',
  },
  {
    mode: 'DND',
    label: 'Do Not Disturb',
    description: 'Silences everything except Critical overrides & VIP emergencies.',
    pillClasses:
      'bg-rose-500/12 text-rose-800 dark:text-rose-300 border-rose-500/30',
    dotClass: 'bg-rose-500',
  },
];
