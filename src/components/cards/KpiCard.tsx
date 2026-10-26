import React from 'react';
import { LucideIcon } from 'lucide-react';

interface KpiCardProps {
  label: string;
  value: string | number;
  description?: string;
  icon?: LucideIcon;
  variant?: 'default' | 'success' | 'warning' | 'info' | 'danger';
}

export const KpiCard: React.FC<KpiCardProps> = ({
  label,
  value,
  description,
  icon: Icon,
  variant = 'default'
}) => {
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
          {label}
        </span>
        {Icon && (
          <div className={`p-1.5 rounded-md ${iconBg} transition-colors flex-shrink-0`}>
            <Icon className="w-4 h-4" aria-hidden="true" />
          </div>
        )}
      </div>

      <div className="mt-2">
        <div className="text-2xl sm:text-3xl font-semibold text-sand-text tabular-nums tracking-tight">
          {value}
        </div>
        {description && (
          <p className="mt-1 text-xs text-sand-text-secondary line-clamp-1">
            {description}
          </p>
        )}
      </div>
    </div>
  );
};
