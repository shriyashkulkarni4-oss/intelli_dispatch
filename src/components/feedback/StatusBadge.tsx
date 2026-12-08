import React from 'react';
import { BackendNotificationStatus } from '../../types/notification';
import { getStatusDisplayName, getStatusBadgeClasses } from '../../utils/formatters';

interface StatusBadgeProps {
  status: BackendNotificationStatus | string;
  size?: 'sm' | 'md';
}

export const StatusBadge: React.FC<StatusBadgeProps> = ({ status, size = 'md' }) => {
  const classes = getStatusBadgeClasses(status);
  const label = getStatusDisplayName(status);

  return (
    <span
      className={`inline-flex items-center gap-1.5 font-medium rounded-md border ${classes.bg} ${classes.text} border-current/15 ${
        size === 'sm' ? 'px-2 py-0.5 text-[11px]' : 'px-2.5 py-1 text-xs'
      }`}
      role="status"
    >
      <span className={`w-1.5 h-1.5 rounded-full ${classes.dot}`} aria-hidden="true" />
      <span>{label}</span>
    </span>
  );
};
