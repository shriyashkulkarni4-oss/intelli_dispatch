import React from 'react';
import { LucideIcon } from 'lucide-react';

interface KpiCardProps {
  label?: string;
  title?: string;
  value: string | number;
  description?: string;
  subtitle?: string;
  icon?: LucideIcon;
  variant?: 'default' | 'success' | 'warning' | 'info' | 'danger';
}

export const KpiCard: React.FC<KpiCardProps> = ({
  label,
  title,
  value,
  description,
  subtitle,
  icon: Icon,
  variant = 'default'
}) => {
  const displayLabel = label ?? title ?? '';
  const displayDesc = description ?? subtitle;
  let iconBg = 'bg-sand-surface-secondary text-sand-text-secondary';
  if (variant === 'success') {
    iconBg = 'bg-status-success-bg text-status-success-text';
  } else if (variant === 'warning') {
    iconBg = 'bg-status-pending-bg text-status-pending-text';
  } else if (variant === 'info') {
    iconBg = 'bg-status-processing-bg text-status-processing-text';
  } else if (variant === 'danger') {
    iconBg = 'bg-status-failed-bg text-status-failed-text';
  }

  return (
    <div className="bg-sand-surface border border-sand-border rounded-lg p-4 shadow-subtle flex flex-col justify-between transition-colors">
      <div className="flex items-start justify-between gap-3">
        <span className="text-xs font-medium text-sand-text-secondary tracking-wide uppercase">
          {displayLabel}
        </span>
        {Icon && (
          <div className={`p-1.5 rounded-md ${iconBg} transition-colors flex-shrink-0`}>
            <Icon className="w-4 h-4" aria-hidden="true" />
          </div>
        )}
      </div>

      <div className="mt-2 min-w-0">
        <div
          className={`font-semibold text-sand-text tabular-nums tracking-tight break-words ${
            typeof value === 'string' && value.length > 14
              ? 'text-lg sm:text-xl leading-snug'
              : 'text-2xl sm:text-3xl'
          }`}
        >
          {value}
        </div>
        {displayDesc && (
          <p className="mt-1 text-xs text-sand-text-secondary line-clamp-1">
            {displayDesc}
          </p>
        )}
      </div>
    </div>
  );
};
