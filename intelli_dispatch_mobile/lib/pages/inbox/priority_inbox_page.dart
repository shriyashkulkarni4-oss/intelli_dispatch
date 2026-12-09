import 'package:flutter/material.dart';
import '../../models/notification_models.dart';
import '../../state/app_state.dart';
import '../../theme/app_theme.dart';
import '../../utils/platform_meta.dart';
import '../../widgets/notification_detail_sheet.dart';
import '../../widgets/platform_badge.dart';

class PriorityInboxPage extends StatefulWidget {
  final AppState appState;
  final VoidCallback onGoToSend;

  const PriorityInboxPage({
    super.key,
    required this.appState,
    required this.onGoToSend,
  });

  @override
  State<PriorityInboxPage> createState() => _PriorityInboxPageState();
}

class _PriorityInboxPageState extends State<PriorityInboxPage> {
  String _searchQuery = '';
  bool _showHeld = true;

  static const _platformTabs = [
    ('all', 'All'),
    ('whatsapp', 'WhatsApp'),
    ('telegram', 'Telegram'),
    ('gmail', 'Gmail'),
    ('linkedin', 'LinkedIn'),
    ('instagram', 'Instagram'),
  ];

  static const _lensOptions = [
    ('smart', 'Smart Rank (MergeSort)'),
    ('priority', 'Priority Score (MergeSort)'),
    ('edf', 'Earliest Deadline (EDF)'),
    ('knapsack', 'Best Batch (0/1 Knapsack)'),
    ('fifo', 'Arrival Order (FIFO)'),
  ];

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    final state = widget.appState;
    final q = _searchQuery.trim().toLowerCase();

    final visibleItems = state.notifications.where((item) {
      if (!_showHeld && item.breakdown.deferredByAvailability) return false;
      if (q.isNotEmpty) {
        return item.sender.toLowerCase().contains(q) ||
            item.message.toLowerCase().contains(q) ||
            item.platform.toLowerCase().contains(q);
      }
      return true;
    }).toList();

    final insights = state.daaInsights;

    return RefreshIndicator(
      color: sand.accent,
      onRefresh: () => state.refreshAll(),
      child: ListView(
        padding: const EdgeInsets.all(14),
        children: [
          if (state.error != null) ...[
            Container(
              padding: const EdgeInsets.all(12),
              margin: const EdgeInsets.only(bottom: 12),
              decoration: BoxDecoration(
                color: sand.failedBg,
                borderRadius: BorderRadius.circular(12),
                border: Border.all(color: sand.failedText.withValues(alpha: 0.3)),
              ),
              child: Row(
                children: [
                  Expanded(
                    child: Text(
                      state.error!,
                      style: TextStyle(fontSize: 12, color: sand.failedText),
                    ),
                  ),
                  TextButton(
                    onPressed: () => state.refreshAll(),
                    child: const Text('Retry'),
                  ),
                ],
              ),
            ),
          ],

          // Toolbar Card
          Card(
            child: Padding(
              padding: const EdgeInsets.all(12),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  TextField(
                    onChanged: (v) => setState(() => _searchQuery = v),
                    decoration: const InputDecoration(
                      prefixIcon: Icon(Icons.search_rounded, size: 18),
                      hintText: 'Search sender, message, or platform...',
                      isDense: true,
                    ),
                  ),
                  const SizedBox(height: 10),
                  Row(
                    children: [
                      Expanded(
                        child: Container(
                          padding: const EdgeInsets.symmetric(horizontal: 10),
                          decoration: BoxDecoration(
                            color: sand.bgSurfaceSecondary,
                            borderRadius: BorderRadius.circular(10),
                            border: Border.all(color: sand.border),
                          ),
                          child: DropdownButtonHideUnderline(
                            child: DropdownButton<String>(
                              value: state.lens,
                              isExpanded: true,
                              dropdownColor: sand.bgSurface,
                              style: TextStyle(
                                fontSize: 12,
                                fontWeight: FontWeight.w600,
                                color: sand.textPrimary,
                              ),
                              items: _lensOptions
                                  .map(
                                    (opt) => DropdownMenuItem(
                                      value: opt.$1,
                                      child: Text(opt.$2,
                                          overflow: TextOverflow.ellipsis),
                                    ),
                                  )
                                  .toList(),
                              onChanged: (val) {
                                if (val != null) state.setLens(val);
                              },
                            ),
                          ),
                        ),
                      ),
                      const SizedBox(width: 8),
                      OutlinedButton.icon(
                        onPressed: widget.onGoToSend,
                        icon: Icon(Icons.send_rounded,
                            size: 14, color: sand.accent),
                        label: const Text('Send'),
                        style: OutlinedButton.styleFrom(
                          foregroundColor: sand.textPrimary,
                          side: BorderSide(color: sand.border),
                          padding: const EdgeInsets.symmetric(
                              horizontal: 10, vertical: 10),
                        ),
                      ),
                      const SizedBox(width: 6),
                      IconButton(
                        tooltip: 'Clear All Notifications',
                        onPressed: state.notifications.isEmpty
                            ? null
                            : () async {
                                await state.clearAllNotifications();
                              },
                        icon: Icon(Icons.delete_outline_rounded,
                            size: 20, color: sand.failedText),
                      ),
                    ],
                  ),
                  const SizedBox(height: 10),
                  // Platform Filter Chips
                  SingleChildScrollView(
                    scrollDirection: Axis.horizontal,
                    child: Row(
                      children: _platformTabs.map((tab) {
                        final selected = state.platformFilter == tab.$1;
                        return Padding(
                          padding: const EdgeInsets.only(right: 6),
                          child: ChoiceChip(
                            label: Text(tab.$2),
                            selected: selected,
                            onSelected: (_) => state.setPlatformFilter(tab.$1),
                            selectedColor: sand.accent,
                            backgroundColor: sand.bgSurfaceSecondary,
                            labelStyle: TextStyle(
                              fontSize: 11.5,
                              fontWeight: FontWeight.w600,
                              color:
                                  selected ? Colors.white : sand.textSecondary,
                            ),
                            side: BorderSide(
                              color: selected ? sand.accent : sand.border,
                            ),
                            visualDensity: VisualDensity.compact,
                          ),
                        );
                      }).toList(),
                    ),
                  ),
                ],
              ),
            ),
          ),

          const SizedBox(height: 10),

          // DAA Insights Strip
          if (insights != null && insights.itemCount > 0) ...[
            Card(
              child: Padding(
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
                child: Wrap(
                  spacing: 12,
                  runSpacing: 6,
                  crossAxisAlignment: WrapCrossAlignment.center,
                  children: [
                    _InsightChip(
                      label: 'Heap Top',
                      value: insights.heapTopScore.toStringAsFixed(0),
                    ),
                    _InsightChip(
                      label: 'Inversions',
                      value: '${insights.priorityInversions}',
                    ),
                    _InsightChip(
                      label: 'EDF Missed',
                      value: '${insights.edfMissedDeadlines}',
                    ),
                    _InsightChip(
                      label: 'Knapsack Batch',
                      value:
                          '${insights.knapsackSelectedIds.length} (${insights.knapsackTotalCostMs}ms)',
                    ),
                    if (state.heldCount > 0)
                      FilterChip(
                        label: Text('Held (${state.heldCount})'),
                        selected: _showHeld,
                        onSelected: (v) => setState(() => _showHeld = v),
                        visualDensity: VisualDensity.compact,
                        labelStyle: const TextStyle(fontSize: 11),
                      ),
                  ],
                ),
              ),
            ),
            const SizedBox(height: 10),
          ],

          // Notification List
          if (state.loading && visibleItems.isEmpty)
            const Padding(
              padding: EdgeInsets.all(40),
              child: Center(child: CircularProgressIndicator()),
            )
          else if (visibleItems.isEmpty)
            Card(
              child: Padding(
                padding: const EdgeInsets.all(28),
                child: Column(
                  children: [
                    Icon(Icons.inbox_rounded,
                        size: 38, color: sand.textSecondary),
                    const SizedBox(height: 10),
                    Text(
                      'No notifications in this view',
                      style: TextStyle(
                        fontWeight: FontWeight.w700,
                        color: sand.textPrimary,
                      ),
                    ),
                    const SizedBox(height: 4),
                    Text(
                      'Send a message from the Send tab to see AI + DAA priority ranking in action.',
                      textAlign: TextAlign.center,
                      style:
                          TextStyle(fontSize: 12, color: sand.textSecondary),
                    ),
                  ],
                ),
              ),
            )
          else
            ...visibleItems.map(
              (item) => Padding(
                padding: const EdgeInsets.only(bottom: 10),
                child: _NotificationCard(
                  item: item,
                  onTap: () => showNotificationDetailSheet(context, item),
                ),
              ),
            ),
        ],
      ),
    );
  }
}

class _InsightChip extends StatelessWidget {
  final String label;
  final String value;

  const _InsightChip({required this.label, required this.value});

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Text(
          '$label: ',
          style: TextStyle(fontSize: 11, color: sand.textSecondary),
        ),
        Text(
          value,
          style: TextStyle(
            fontSize: 11.5,
            fontWeight: FontWeight.w700,
            color: sand.accent,
          ),
        ),
      ],
    );
  }
}

class _NotificationCard extends StatelessWidget {
  final RankedNotification item;
  final VoidCallback onTap;

  const _NotificationCard({required this.item, required this.onTap});

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    final b = item.breakdown;

    return Card(
      child: InkWell(
        borderRadius: BorderRadius.circular(14),
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.all(14),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Expanded(
                    child: Row(
                      children: [
                        Flexible(
                          child: Text(
                            item.sender,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                              fontSize: 14,
                              fontWeight: FontWeight.w700,
                              color: sand.textPrimary,
                            ),
                          ),
                        ),
                        if (b.vipSender) ...[
                          const SizedBox(width: 5),
                          Icon(Icons.workspace_premium_rounded,
                              size: 15, color: Colors.amber.shade600),
                        ],
                        if (b.deferredByAvailability) ...[
                          const SizedBox(width: 5),
                          Icon(Icons.pause_circle_filled_rounded,
                              size: 14, color: sand.pendingText),
                        ],
                      ],
                    ),
                  ),
                  const SizedBox(width: 8),
                  PriorityBadge(score: b.effectiveScore),
                ],
              ),
              const SizedBox(height: 6),
              Text(
                item.message,
                maxLines: 2,
                overflow: TextOverflow.ellipsis,
                style: TextStyle(
                  fontSize: 13,
                  height: 1.35,
                  color: sand.textPrimary.withValues(alpha: 0.9),
                ),
              ),
              const SizedBox(height: 10),
              Wrap(
                spacing: 6,
                runSpacing: 6,
                crossAxisAlignment: WrapCrossAlignment.center,
                children: [
                  PlatformBadge(platform: item.platform, compact: true),
                  StatusBadge(status: item.status),
                  Text(
                    formatDeadline(item.deadlineHours),
                    style: TextStyle(
                      fontSize: 11,
                      fontWeight: FontWeight.w600,
                      color: item.deadlineHours <= 4
                          ? sand.failedText
                          : sand.textSecondary,
                    ),
                  ),
                  Text(
                    '· ${formatRelativeTime(item.createdAt)}',
                    style: TextStyle(fontSize: 11, color: sand.textSecondary),
                  ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}
