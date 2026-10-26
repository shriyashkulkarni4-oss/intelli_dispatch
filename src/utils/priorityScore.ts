import { PriorityTier } from '../types/notification';

/**
 * Deterministic Simulated Priority Score Calculation
 * 
 * Formula:
 * - Urgency (1–5): Up to 35 points ((urgency / 5) * 35)
 * - Base Importance (1–5): Up to 35 points ((baseImportance / 5) * 35)
 * - Deadline Proximity: Up to 30 points based on hours remaining:
 *     <= 1 hr: 30 pts
 *     <= 4 hrs: 26 pts
 *     <= 12 hrs: 20 pts
 *     <= 24 hrs: 14 pts
 *     <= 48 hrs: 8 pts
 *     > 48 hrs: 4 pts
 * 
 * Result is clamped to [0, 100] and rounded to integer.
 * Note: Clearly labelled as a deterministic demo formula, not an ML prediction.
 */
export function calculateSimulatedPriorityScore(
  urgency: number,
  baseImportance: number,
  deadlineHours: number = 24
): number {
  const safeUrgency = Math.max(1, Math.min(5, Number(urgency) || 3));
  const safeImportance = Math.max(1, Math.min(5, Number(baseImportance) || 3));
  const safeDeadline = Math.max(0, Number(deadlineHours) || 24);

  const urgencyPoints = (safeUrgency / 5) * 35;
  const importancePoints = (safeImportance / 5) * 35;

  let deadlinePoints = 14;
  if (safeDeadline <= 1) {
    deadlinePoints = 30;
  } else if (safeDeadline <= 4) {
    deadlinePoints = 26;
  } else if (safeDeadline <= 12) {
    deadlinePoints = 20;
  } else if (safeDeadline <= 24) {
    deadlinePoints = 14;
  } else if (safeDeadline <= 48) {
    deadlinePoints = 8;
  } else {
    deadlinePoints = 4;
  }

  const total = Math.round(urgencyPoints + importancePoints + deadlinePoints);
  return Math.max(0, Math.min(100, total));
}

export function getPriorityTier(score: number): PriorityTier {
  if (score >= 90) return 'critical';
  if (score >= 70) return 'high';
  if (score >= 40) return 'medium';
  return 'low';
}

export function getPriorityBadgeColor(tier: PriorityTier): { text: string; bg: string; border: string } {
  switch (tier) {
    case 'critical':
      return { text: '#A84D46', bg: '#F5E7E4', border: '#E2BCB8' };
    case 'high':
      return { text: '#946A2D', bg: '#F5EBDD', border: '#E3CFB8' };
    case 'medium':
      return { text: '#526C83', bg: '#E8EEF3', border: '#BFCFDC' };
    case 'low':
    default:
      return { text: '#74695E', bg: '#EEE6DB', border: '#D8CEC1' };
  }
}
