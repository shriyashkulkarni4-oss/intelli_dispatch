import 'package:flutter/material.dart';
import '../models/notification_models.dart';
import '../theme/app_theme.dart';
import '../utils/platform_meta.dart';
import 'platform_badge.dart';

Future<void> showNotificationDetailSheet(
  BuildContext context,
  RankedNotification item,
) {
  return showModalBottomSheet<void>(
    context: context,
    isScrollControlled: true,
    backgroundColor: Colors.transparent,
    builder: (ctx) => _NotificationDetailContent(item: item),
  );
}

class _NotificationDetailContent extends StatelessWidget {
  final RankedNotification item;

  const _NotificationDetailContent({required this.item});

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    final b = item.breakdown;

    return DraggableScrollableSheet(
      initialChildSize: 0.78,
      maxChildSize: 0.94,
      minChildSize: 0.45,
      builder: (context, scrollController) {
        return Container(
          decoration: BoxDecoration(
            color: sand.bgSurface,
            borderRadius: const BorderRadius.vertical(top: Radius.circular(20)),
            border: Border.all(color: sand.border),
          ),
          child: ListView(
            controller: scrollController,
            padding: const EdgeInsets.fromLTRB(18, 12, 18, 24),
            children: [
              Center(
                child: Container(
                  width: 40,
                  height: 4,
                  decoration: BoxDecoration(
                    color: sand.borderStrong,
                    borderRadius: BorderRadius.circular(999),
                  ),
                ),
              ),
              const SizedBox(height: 14),
              Row(
                children: [
                  CircleAvatar(
                    radius: 20,
                    backgroundColor: sand.accent,
                    child: Text(
                      item.sender
                          .substring(0, item.sender.length.clamp(0, 2))
                          .toUpperCase(),
                      style: const TextStyle(
                        color: Colors.white,
                        fontWeight: FontWeight.w700,
                        fontSize: 13,
                      ),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            Flexible(
                              child: Text(
                                item.sender,
                                style: TextStyle(
                                  fontSize: 16,
                                  fontWeight: FontWeight.w700,
                                  color: sand.textPrimary,
                                ),
                                overflow: TextOverflow.ellipsis,
                              ),
                            ),
                            if (b.vipSender) ...[
                              const SizedBox(width: 6),
                              Icon(Icons.workspace_premium_rounded,
                                  size: 16, color: Colors.amber.shade600),
                            ],
                          ],
                        ),
                        const SizedBox(height: 2),
                        Text(
                          '${item.senderType} · ${item.category} · ${formatRelativeTime(item.createdAt)}',
                          style:
                              TextStyle(fontSize: 11.5, color: sand.textSecondary),
                        ),
                      ],
                    ),
                  ),
                  PriorityBadge(score: b.effectiveScore),
                ],
              ),
              const SizedBox(height: 12),
              Wrap(
                spacing: 8,
                runSpacing: 6,
                children: [
                  PlatformBadge(platform: item.platform),
                  StatusBadge(status: item.status),
                  _InfoPill(
                    icon: Icons.schedule_rounded,
                    label: formatDeadline(item.deadlineHours),
                  ),
                  if (item.ratingSource != null && item.ratingSource!.isNotEmpty)
                    _InfoPill(
                      icon: Icons.auto_awesome_rounded,
                      label: item.ratingSource!,
                    ),
                ],
              ),
              const SizedBox(height: 16),
              Container(
                padding: const EdgeInsets.all(14),
                decoration: BoxDecoration(
                  color: sand.bgSurfaceSecondary,
                  borderRadius: BorderRadius.circular(12),
                  border: Border.all(color: sand.border),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      item.message,
                      style: TextStyle(
                        fontSize: 14,
                        height: 1.45,
                        color: sand.textPrimary,
                      ),
                    ),
                    if (item.aiReason != null && item.aiReason!.isNotEmpty) ...[
                      const SizedBox(height: 10),
                      Divider(color: sand.border, height: 1),
                      const SizedBox(height: 8),
                      Row(
                        children: [
                          Icon(Icons.auto_awesome, size: 14, color: sand.accent),
                          const SizedBox(width: 6),
                          Expanded(
                            child: Text(
                              'AI Reason: ${item.aiReason}',
                              style: TextStyle(
                                fontSize: 11.5,
                                fontStyle: FontStyle.italic,
                                color: sand.textSecondary,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ],
                  ],
                ),
              ),
              const SizedBox(height: 16),
              Text(
                'PRIORITY BREAKDOWN',
                style: TextStyle(
                  fontSize: 11,
                  fontWeight: FontWeight.w700,
                  letterSpacing: 0.7,
                  color: sand.textSecondary,
                ),
              ),
              const SizedBox(height: 10),
              _BreakdownRow(
                label: 'Urgency (${item.urgency}/5)',
                value: b.urgencyPoints,
                max: 35,
              ),
              _BreakdownRow(
                label: 'Sender Importance (${item.baseImportance}/5)',
                value: b.senderPoints,
                max: 35,
              ),
              _BreakdownRow(
                label: 'Deadline Proximity',
                value: b.deadlinePoints,
                max: 30,
              ),
              _BreakdownRow(
                label: 'Platform Weightage',
                value: b.platformPoints,
                max: 15,
              ),
              if (b.availabilityDecision.isNotEmpty) ...[
                const SizedBox(height: 10),
                Container(
                  padding: const EdgeInsets.all(10),
                  decoration: BoxDecoration(
                    color: b.deferredByAvailability
                        ? sand.pendingBg
                        : sand.successBg,
                    borderRadius: BorderRadius.circular(10),
                  ),
                  child: Row(
                    children: [
                      Icon(
                        b.deferredByAvailability
                            ? Icons.pause_circle_outline_rounded
                            : Icons.check_circle_outline_rounded,
                        size: 16,
                        color: b.deferredByAvailability
                            ? sand.pendingText
                            : sand.successText,
                      ),
                      const SizedBox(width: 8),
                      Expanded(
                        child: Text(
                          b.availabilityDecision,
                          style: TextStyle(
                            fontSize: 12,
                            fontWeight: FontWeight.w600,
                            color: b.deferredByAvailability
                                ? sand.pendingText
                                : sand.successText,
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
              ],
              if (b.reasons.isNotEmpty) ...[
                const SizedBox(height: 14),
                Text(
                  'RANKING SIGNALS',
                  style: TextStyle(
                    fontSize: 11,
                    fontWeight: FontWeight.w700,
                    letterSpacing: 0.7,
                    color: sand.textSecondary,
                  ),
                ),
                const SizedBox(height: 6),
                ...b.reasons.map(
                  (r) => Padding(
                    padding: const EdgeInsets.only(bottom: 4),
                    child: Row(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text('• ', style: TextStyle(color: sand.accent)),
                        Expanded(
                          child: Text(
                            r,
                            style: TextStyle(
                              fontSize: 12,
                              color: sand.textSecondary,
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              ],
            ],
          ),
        );
      },
    );
  }
}

class _InfoPill extends StatelessWidget {
  final IconData icon;
  final String label;

  const _InfoPill({required this.icon, required this.label});

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
      decoration: BoxDecoration(
        color: sand.bgSurfaceSecondary,
        borderRadius: BorderRadius.circular(999),
        border: Border.all(color: sand.border),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(icon, size: 12, color: sand.textSecondary),
          const SizedBox(width: 4),
          Text(
            label,
            style: TextStyle(
              fontSize: 10.5,
              fontWeight: FontWeight.w600,
              color: sand.textPrimary,
            ),
          ),
        ],
      ),
    );
  }
}

class _BreakdownRow extends StatelessWidget {
  final String label;
  final double value;
  final double max;

  const _BreakdownRow({
    required this.label,
    required this.value,
    required this.max,
  });

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    final ratio = (value.abs() / max).clamp(0.0, 1.0);
    return Padding(
      padding: const EdgeInsets.only(bottom: 8),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(label,
                  style: TextStyle(fontSize: 12, color: sand.textPrimary)),
              Text(
                '${value >= 0 ? '+' : ''}${value.toStringAsFixed(1)} pts',
                style: TextStyle(
                  fontSize: 12,
                  fontWeight: FontWeight.w700,
                  color: value < 0 ? sand.failedText : sand.accent,
                ),
              ),
            ],
          ),
          const SizedBox(height: 4),
          ClipRRect(
            borderRadius: BorderRadius.circular(999),
            child: LinearProgressIndicator(
              value: ratio,
              minHeight: 6,
              backgroundColor: sand.bgSurfaceSecondary,
              valueColor: AlwaysStoppedAnimation<Color>(
                value < 0 ? sand.failedText : sand.accent,
              ),
            ),
          ),
        ],
      ),
    );
  }
}
