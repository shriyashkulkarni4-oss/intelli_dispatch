import 'package:flutter/material.dart';
import '../theme/app_theme.dart';
import '../utils/platform_meta.dart';

class PlatformBadge extends StatelessWidget {
  final String platform;
  final bool compact;

  const PlatformBadge({
    super.key,
    required this.platform,
    this.compact = false,
  });

  @override
  Widget build(BuildContext context) {
    final meta = PlatformCatalog.of(platform);
    return Container(
      padding: EdgeInsets.symmetric(
        horizontal: compact ? 7 : 9,
        vertical: compact ? 3 : 4,
      ),
      decoration: BoxDecoration(
        color: meta.accent.withValues(alpha: 0.12),
        borderRadius: BorderRadius.circular(999),
        border: Border.all(color: meta.accent.withValues(alpha: 0.35)),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(meta.icon, size: 12, color: meta.accent),
          const SizedBox(width: 4),
          Text(
            compact ? meta.shortLabel : meta.label,
            style: TextStyle(
              fontSize: 10.5,
              fontWeight: FontWeight.w700,
              color: meta.accent,
            ),
          ),
        ],
      ),
    );
  }
}

class PriorityBadge extends StatelessWidget {
  final double score;

  const PriorityBadge({super.key, required this.score});

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    final String label;
    final Color fg;
    final Color bg;
    if (score >= 85) {
      label = 'Critical';
      fg = sand.failedText;
      bg = sand.failedBg;
    } else if (score >= 70) {
      label = 'High';
      fg = sand.pendingText;
      bg = sand.pendingBg;
    } else if (score >= 45) {
      label = 'Medium';
      fg = sand.processingText;
      bg = sand.processingBg;
    } else {
      label = 'Low';
      fg = sand.textSecondary;
      bg = sand.bgSurfaceSecondary;
    }

    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
      decoration: BoxDecoration(
        color: bg,
        borderRadius: BorderRadius.circular(999),
        border: Border.all(color: fg.withValues(alpha: 0.3)),
      ),
      child: Text(
        '$label · ${score.round()}',
        style: TextStyle(
          fontSize: 10.5,
          fontWeight: FontWeight.w700,
          color: fg,
        ),
      ),
    );
  }
}

class StatusBadge extends StatelessWidget {
  final String status;

  const StatusBadge({super.key, required this.status});

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    final upper = status.toUpperCase();
    Color fg = sand.textSecondary;
    Color bg = sand.bgSurfaceSecondary;
    if (upper == 'SENT') {
      fg = sand.successText;
      bg = sand.successBg;
    } else if (upper == 'PRIORITIZED' || upper == 'QUEUED') {
      fg = sand.pendingText;
      bg = sand.pendingBg;
    } else if (upper == 'PROCESSING') {
      fg = sand.processingText;
      bg = sand.processingBg;
    } else if (upper == 'FAILED') {
      fg = sand.failedText;
      bg = sand.failedBg;
    }

    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
      decoration: BoxDecoration(
        color: bg,
        borderRadius: BorderRadius.circular(999),
      ),
      child: Text(
        statusDisplayName(status),
        style: TextStyle(fontSize: 10.5, fontWeight: FontWeight.w700, color: fg),
      ),
    );
  }
}
