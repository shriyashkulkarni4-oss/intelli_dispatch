import React from 'react';
import { LucideIcon, Inbox } from 'lucide-react';

interface EmptyStateProps {
  title: string;
  description: string;
  icon?: LucideIcon;
  actionText?: string;
  actionLabel?: string;
  onAction?: () => void;
}

export const EmptyState: React.FC<EmptyStateProps> = ({
  title,
  description,
  icon: Icon = Inbox,
  actionText,
  actionLabel,
  onAction
}) => {
  const btnText = actionText ?? actionLabel;
  return (
    <div className="flex flex-col items-center justify-center py-12 px-4 text-center border border-dashed border-sand-border rounded-lg bg-sand-surface/50">
      <div className="p-3 bg-sand-surface-secondary text-sand-text-secondary rounded-full mb-3">
        <Icon className="w-6 h-6" aria-hidden="true" />
      </div>
      <h3 className="text-sm font-semibold text-sand-text mb-1">{title}</h3>
      <p className="text-xs text-sand-text-secondary max-w-sm mb-4">{description}</p>
      {btnText && onAction && (
        <button
          onClick={onAction}
          className="px-3 py-1.5 text-xs font-medium bg-sand-accent text-white dark:text-sand-text rounded-md hover:bg-sand-accent-hover transition-colors shadow-sm"
        >
          {btnText}
        </button>
      )}
    </div>
  );
};
