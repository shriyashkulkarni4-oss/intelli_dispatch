import 'package:flutter/material.dart';

class PlatformMeta {
  final String id;
  final String label;
  final String shortLabel;
  final Color accent;
  final IconData icon;

  const PlatformMeta({
    required this.id,
    required this.label,
    required this.shortLabel,
    required this.accent,
    required this.icon,
  });
}

class PlatformCatalog {
  PlatformCatalog._();

  static const Map<String, PlatformMeta> all = {
    'whatsapp': PlatformMeta(
      id: 'whatsapp',
      label: 'WhatsApp',
      shortLabel: 'WA',
      accent: Color(0xFF10B981),
      icon: Icons.chat_bubble_rounded,
    ),
    'telegram': PlatformMeta(
      id: 'telegram',
      label: 'Telegram',
      shortLabel: 'TG',
      accent: Color(0xFF0EA5E9),
      icon: Icons.send_rounded,
    ),
    'gmail': PlatformMeta(
      id: 'gmail',
      label: 'Gmail / Mail',
      shortLabel: 'Mail',
      accent: Color(0xFFF43F5E),
      icon: Icons.mail_rounded,
    ),
    'github': PlatformMeta(
      id: 'github',
      label: 'GitHub',
      shortLabel: 'GH',
      accent: Color(0xFF57534E),
      icon: Icons.code_rounded,
    ),
    'instagram': PlatformMeta(
      id: 'instagram',
      label: 'Instagram',
      shortLabel: 'IG',
      accent: Color(0xFFD946EF),
      icon: Icons.camera_alt_rounded,
    ),
    'linkedin': PlatformMeta(
      id: 'linkedin',
      label: 'LinkedIn',
      shortLabel: 'IN',
      accent: Color(0xFF0A66C2),
      icon: Icons.work_rounded,
    ),
    'x': PlatformMeta(
      id: 'x',
      label: 'X (Twitter)',
      shortLabel: 'X',
      accent: Color(0xFF475569),
      icon: Icons.alternate_email_rounded,
    ),
  };

  static PlatformMeta of(String platform) {
    final key = platform.trim().toLowerCase();
    return all[key] ??
        PlatformMeta(
          id: key.isEmpty ? 'manual' : key,
          label: platform.isEmpty ? 'Direct' : platform,
          shortLabel:
              (platform.isEmpty ? 'APP' : platform).substring(0, platform.length.clamp(0, 3)).toUpperCase(),
          accent: const Color(0xFF98724F),
          icon: Icons.notifications_rounded,
        );
  }
}

class AvailabilityOption {
  final String mode;
  final String label;
  final String shortLabel;
  final String description;
  final Color dotColor;

  const AvailabilityOption({
    required this.mode,
    required this.label,
    required this.shortLabel,
    required this.description,
    required this.dotColor,
  });
}

const List<AvailabilityOption> availabilityOptions = [
  AvailabilityOption(
    mode: 'AVAILABLE',
    label: 'Available',
    shortLabel: 'Available',
    description: 'All notifications ranked by priority, sender & deadline.',
    dotColor: Color(0xFF10B981),
  ),
  AvailabilityOption(
    mode: 'BUSY',
    label: 'Busy',
    shortLabel: 'Busy',
    description: 'Boosts tight deadlines (<= 4h) and high urgency messages.',
    dotColor: Color(0xFFF59E0B),
  ),
  AvailabilityOption(
    mode: 'FOCUS_MODE',
    label: 'Focus Mode',
    shortLabel: 'Focus',
    description: 'Holds low-priority alerts below threshold; lets VIPs & urgent tasks through.',
    dotColor: Color(0xFF6366F1),
  ),
  AvailabilityOption(
    mode: 'DND',
    label: 'Do Not Disturb',
    shortLabel: 'DND',
    description: 'Silences everything except Critical overrides & VIP emergencies.',
    dotColor: Color(0xFFF43F5E),
  ),
];

String formatRelativeTime(String? iso) {
  if (iso == null || iso.isEmpty) return '';
  final dt = DateTime.tryParse(iso)?.toLocal();
  if (dt == null) return iso;
  final diff = DateTime.now().difference(dt);
  if (diff.inSeconds < 60) return 'just now';
  if (diff.inMinutes < 60) return '${diff.inMinutes}m ago';
  if (diff.inHours < 24) return '${diff.inHours}h ago';
  return '${diff.inDays}d ago';
}

String formatDeadline(double hours) {
  if (hours < 1) {
    final mins = (hours * 60).round().clamp(1, 59);
    return '${mins}m left';
  }
  if (hours < 24) {
    return '${hours.toStringAsFixed(hours % 1 == 0 ? 0 : 1)}h left';
  }
  final days = (hours / 24).toStringAsFixed(1);
  return '${days}d left';
}

String statusDisplayName(String raw) {
  switch (raw.toUpperCase()) {
    case 'SENT':
      return 'Delivered';
    case 'PRIORITIZED':
      return 'Prioritized';
    case 'QUEUED':
      return 'Queued';
    case 'PROCESSING':
      return 'Processing';
    case 'FAILED':
      return 'Failed';
    case 'RECEIVED':
      return 'Received';
    default:
      return raw;
  }
}
