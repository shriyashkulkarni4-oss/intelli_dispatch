import React from 'react';
import { getPriorityTier } from '../../utils/priorityScore';

interface PriorityBadgeProps {
  score: number;
  showTier?: boolean;
}

export const PriorityBadge: React.FC<PriorityBadgeProps> = ({ score, showTier = true }) => {
  const tier = getPriorityTier(score);

  // Styled according to Sand & Espresso palette
  let bgClass = 'bg-[#EEE6DB] dark:bg-[#332B25]';
  let textClass = 'text-[#74695E] dark:text-[#C1B4A5]';
  let borderClass = 'border-[#D8CEC1] dark:border-[#4A4037]';
  let tierLabel = 'Low';

  if (tier === 'critical') {
    bgClass = 'bg-[#F5E7E4] dark:bg-[#3D2321]';
    textClass = 'text-[#A84D46] dark:text-[#E8857E]';
    borderClass = 'border-[#E2BCB8] dark:border-[#633532]';
    tierLabel = 'Critical';
  } else if (tier === 'high') {
    bgClass = 'bg-[#F5EBDD] dark:bg-[#3B2F1F]';
    textClass = 'text-[#946A2D] dark:text-[#E5B674]';
    borderClass = 'border-[#E3CFB8] dark:border-[#5E472B]';
    tierLabel = 'High';
  } else if (tier === 'medium') {
    bgClass = 'bg-[#E8EEF3] dark:bg-[#22313E]';
    textClass = 'text-[#526C83] dark:text-[#8CAECB]';
    borderClass = 'border-[#BFCFDC] dark:border-[#384E62]';
    tierLabel = 'Medium';
  }

  return (
    <span
      className={`inline-flex items-center gap-1.5 px-2 py-0.5 rounded text-xs font-semibold tabular-nums border ${bgClass} ${textClass} ${borderClass}`}
      title={`Simulated Priority Score: ${score}/100 (${tierLabel})`}
    >
      <span>{score}</span>
      {showTier && (
        <span className="text-[10px] font-normal uppercase tracking-wider opacity-80">
          • {tierLabel}
        </span>
      )}
    </span>
  );
};
