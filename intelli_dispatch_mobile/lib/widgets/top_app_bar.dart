import 'package:flutter/material.dart';
import '../state/app_state.dart';
import '../theme/app_theme.dart';
import '../utils/platform_meta.dart';

class TopHeadingBar extends StatelessWidget implements PreferredSizeWidget {
  final AppState appState;
  final String title;
  final String subtitle;
  final VoidCallback onOpenSettings;

  const TopHeadingBar({
    super.key,
    required this.appState,
    required this.title,
    required this.subtitle,
    required this.onOpenSettings,
  });

  @override
  Size get preferredSize => const Size.fromHeight(62);

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    final currentMode = appState.availability?.mode ?? 'AVAILABLE';
    final currentOpt = availabilityOptions.firstWhere(
      (o) => o.mode == currentMode,
      orElse: () => availabilityOptions.first,
    );
    final isDark = appState.themeMode == ThemeMode.dark;
    final userName = appState.user?.name ?? 'User';
    final initials =
        userName.substring(0, userName.length.clamp(0, 2)).toUpperCase();

    return AppBar(
      toolbarHeight: 62,
      titleSpacing: 14,
      bottom: PreferredSize(
        preferredSize: const Size.fromHeight(1),
        child: Container(height: 1, color: sand.border),
      ),
      title: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Row(
            children: [
              Flexible(
                child: Text(
                  title,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: TextStyle(
                    fontSize: 17,
                    fontWeight: FontWeight.w700,
                    color: sand.textPrimary,
                  ),
                ),
              ),
              const SizedBox(width: 6),
              Container(
                width: 7,
                height: 7,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  color: appState.liveConnected
                      ? const Color(0xFF10B981)
                      : const Color(0xFFF59E0B),
                ),
              ),
            ],
          ),
          Text(
            subtitle,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: TextStyle(fontSize: 11, color: sand.textSecondary),
          ),
        ],
      ),
      actions: [
        // Compact Availability Mode Switcher
        PopupMenuButton<String>(
          tooltip: 'Availability Mode',
          onSelected: (mode) => appState.updateAvailability({'mode': mode}),
          color: sand.bgSurface,
          itemBuilder: (context) => availabilityOptions
              .map(
                (opt) => PopupMenuItem<String>(
                  value: opt.mode,
                  child: Row(
                    children: [
                      Container(
                        width: 8,
                        height: 8,
                        decoration: BoxDecoration(
                          shape: BoxShape.circle,
                          color: opt.dotColor,
                        ),
                      ),
                      const SizedBox(width: 8),
                      Expanded(
                        child: Text(
                          opt.label,
                          style: TextStyle(
                            fontSize: 13,
                            fontWeight: opt.mode == currentMode
                                ? FontWeight.w700
                                : FontWeight.w500,
                            color: sand.textPrimary,
                          ),
                        ),
                      ),
                      if (opt.mode == currentMode)
                        Icon(Icons.check_rounded, size: 16, color: sand.accent),
                    ],
                  ),
                ),
              )
              .toList(),
          child: Container(
            padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 5),
            decoration: BoxDecoration(
              color: sand.bgSurfaceSecondary,
              borderRadius: BorderRadius.circular(8),
              border: Border.all(color: sand.border),
            ),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                Container(
                  width: 7,
                  height: 7,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    color: currentOpt.dotColor,
                  ),
                ),
                const SizedBox(width: 5),
                Text(
                  currentOpt.shortLabel,
                  style: TextStyle(
                    fontSize: 11.5,
                    fontWeight: FontWeight.w700,
                    color: sand.textPrimary,
                  ),
                ),
                Icon(Icons.arrow_drop_down_rounded,
                    size: 16, color: sand.textSecondary),
              ],
            ),
          ),
        ),
        const SizedBox(width: 4),
        // Theme toggle
        IconButton(
          tooltip: isDark ? 'Switch to Light theme' : 'Switch to Dark theme',
          onPressed: appState.toggleTheme,
          icon: Icon(
            isDark ? Icons.wb_sunny_rounded : Icons.nightlight_round,
            size: 20,
            color: isDark ? Colors.amber.shade300 : sand.textSecondary,
          ),
        ),
        // Settings Icon in Top Heading Bar (as requested)
        IconButton(
          tooltip: 'Settings',
          onPressed: onOpenSettings,
          icon: Icon(Icons.settings_rounded, size: 20, color: sand.textPrimary),
        ),
        // User Avatar & Sign Out Menu
        PopupMenuButton<String>(
          tooltip: userName,
          color: sand.bgSurface,
          onSelected: (val) {
            if (val == 'logout') {
              appState.logout();
            }
          },
          itemBuilder: (context) => [
            PopupMenuItem<String>(
              enabled: false,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(userName,
                      style: TextStyle(
                          fontWeight: FontWeight.w700,
                          color: sand.textPrimary,
                          fontSize: 13)),
                  Text(appState.user?.email ?? '',
                      style:
                          TextStyle(color: sand.textSecondary, fontSize: 11)),
                ],
              ),
            ),
            const PopupMenuDivider(),
            PopupMenuItem<String>(
              value: 'logout',
              child: Row(
                children: [
                  Icon(Icons.logout_rounded, size: 16, color: sand.failedText),
                  const SizedBox(width: 8),
                  Text('Sign Out',
                      style: TextStyle(
                          color: sand.failedText,
                          fontWeight: FontWeight.w600,
                          fontSize: 13)),
                ],
              ),
            ),
          ],
          child: Padding(
            padding: const EdgeInsets.only(right: 12, left: 2),
            child: CircleAvatar(
              radius: 14,
              backgroundColor: sand.accent,
              child: Text(
                initials,
                style: const TextStyle(
                  color: Colors.white,
                  fontSize: 11,
                  fontWeight: FontWeight.w700,
                ),
              ),
            ),
          ),
        ),
      ],
    );
  }
}
