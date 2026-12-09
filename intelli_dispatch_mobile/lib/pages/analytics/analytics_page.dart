import 'package:flutter/material.dart';
import '../../models/notification_models.dart';
import '../../state/app_state.dart';
import '../../theme/app_theme.dart';
import '../../utils/platform_meta.dart';
import '../../widgets/kpi_card.dart';

class AnalyticsPage extends StatefulWidget {
  final AppState appState;

  const AnalyticsPage({super.key, required this.appState});

  @override
  State<AnalyticsPage> createState() => _AnalyticsPageState();
}

class _AnalyticsPageState extends State<AnalyticsPage> {
  List<ProcessingLogEntry> _logs = [];
  LogCompressionReport? _compression;
  bool _compressing = false;

  @override
  void initState() {
    super.initState();
    _loadLogs();
  }

  Future<void> _loadLogs() async {
    try {
      final list = await widget.appState.api.getLogs();
      if (mounted) setState(() => _logs = list);
    } catch (_) {}
  }

  Future<void> _compressLogs() async {
    setState(() => _compressing = true);
    try {
      final report = await widget.appState.api.compressLogs();
      if (mounted) setState(() => _compression = report);
      await widget.appState.refreshAll(silent: true);
    } finally {
      if (mounted) setState(() => _compressing = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    final state = widget.appState;
    final m = state.metrics;

    final platformCounts = <String, int>{};
    final statusCounts = <String, int>{};
    for (final n in state.notifications) {
      platformCounts[n.platform] = (platformCounts[n.platform] ?? 0) + 1;
      statusCounts[n.status] = (statusCounts[n.status] ?? 0) + 1;
    }
    final maxPlatform = platformCounts.values.isEmpty
        ? 1
        : platformCounts.values.reduce((a, b) => a > b ? a : b);

    return RefreshIndicator(
      color: sand.accent,
      onRefresh: () async {
        await state.refreshAll();
        await _loadLogs();
      },
      child: ListView(
        padding: const EdgeInsets.all(14),
        children: [
          GridView.count(
            crossAxisCount: 2,
            shrinkWrap: true,
            physics: const NeverScrollableScrollPhysics(),
            mainAxisSpacing: 10,
            crossAxisSpacing: 10,
            childAspectRatio: 1.55,
            children: [
              KpiCard(
                label: 'Processed Total',
                value: '${m?.totalProcessed ?? 0}',
                description:
                    '${m?.sentCount ?? 0} sent · ${m?.failedCount ?? 0} failed',
                icon: Icons.check_circle_outline_rounded,
              ),
              KpiCard(
                label: 'Live Throughput',
                value: '${(m?.throughputPerSec ?? 0).round()} /s',
                description: 'Measured worker rate',
                icon: Icons.bolt_rounded,
              ),
              KpiCard(
                label: 'Avg Queue Wait',
                value: '${(m?.avgQueueWaitMs ?? 0).toStringAsFixed(2)} ms',
                description:
                    'Proc: ${(m?.avgProcessingTimeMs ?? 0).toStringAsFixed(2)} ms',
                icon: Icons.schedule_rounded,
              ),
              KpiCard(
                label: 'Huffman Ratio',
                value: '${(m?.lastCompressionRatio ?? 1).toStringAsFixed(2)}x',
                description: '${m?.storedLogCount ?? 0} stored logs',
                icon: Icons.archive_rounded,
              ),
            ],
          ),
          const SizedBox(height: 14),
          // Platform Volume Chart
          Card(
            child: Padding(
              padding: const EdgeInsets.all(14),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Icon(Icons.bar_chart_rounded,
                          size: 18, color: sand.accent),
                      const SizedBox(width: 8),
                      Text(
                        'Volume by Platform',
                        style: TextStyle(
                          fontSize: 14,
                          fontWeight: FontWeight.w700,
                          color: sand.textPrimary,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  if (platformCounts.isEmpty)
                    Text(
                      'Send messages to view live platform distribution.',
                      style: TextStyle(fontSize: 12, color: sand.textSecondary),
                    )
                  else
                    ...platformCounts.entries.map((entry) {
                      final meta = PlatformCatalog.of(entry.key);
                      final ratio = entry.value / maxPlatform;
                      return Padding(
                        padding: const EdgeInsets.only(bottom: 10),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Row(
                              mainAxisAlignment: MainAxisAlignment.spaceBetween,
                              children: [
                                Text(meta.label,
                                    style: TextStyle(
                                        fontSize: 12,
                                        fontWeight: FontWeight.w600,
                                        color: sand.textPrimary)),
                                Text('${entry.value}',
                                    style: TextStyle(
                                        fontSize: 12,
                                        fontWeight: FontWeight.w700,
                                        color: meta.accent)),
                              ],
                            ),
                            const SizedBox(height: 4),
                            ClipRRect(
                              borderRadius: BorderRadius.circular(999),
                              child: LinearProgressIndicator(
                                value: ratio,
                                minHeight: 8,
                                backgroundColor: sand.bgSurfaceSecondary,
                                valueColor:
                                    AlwaysStoppedAnimation<Color>(meta.accent),
                              ),
                            ),
                          ],
                        ),
                      );
                    }),
                ],
              ),
            ),
          ),
          const SizedBox(height: 14),
          // Huffman Log Compression
          Card(
            child: Padding(
              padding: const EdgeInsets.all(14),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Icon(Icons.compress_rounded,
                          size: 18, color: sand.accent),
                      const SizedBox(width: 8),
                      Expanded(
                        child: Text(
                          'Huffman Log Compression (Unit IV)',
                          style: TextStyle(
                            fontSize: 14,
                            fontWeight: FontWeight.w700,
                            color: sand.textPrimary,
                          ),
                        ),
                      ),
                      FilledButton(
                        onPressed: _compressing ? null : _compressLogs,
                        style: FilledButton.styleFrom(
                          backgroundColor: sand.accent,
                          foregroundColor: Colors.white,
                          padding: const EdgeInsets.symmetric(
                              horizontal: 12, vertical: 8),
                        ),
                        child: Text(
                          _compressing ? 'Compressing...' : 'Compress',
                          style: const TextStyle(fontSize: 12),
                        ),
                      ),
                    ],
                  ),
                  if (_compression != null) ...[
                    const SizedBox(height: 12),
                    Wrap(
                      spacing: 12,
                      runSpacing: 8,
                      children: [
                        _StatPill(
                            label: 'Entries',
                            value: '${_compression!.logEntriesCompressed}'),
                        _StatPill(
                            label: 'Original',
                            value: '${_compression!.originalBytes} B'),
                        _StatPill(
                            label: 'Compressed',
                            value: '${_compression!.totalCompressedBytes} B'),
                        _StatPill(
                            label: 'Savings',
                            value:
                                '${_compression!.spaceSavingsPercent.toStringAsFixed(1)}%'),
                        _StatPill(
                            label: 'Verified',
                            value: _compression!.roundtripVerified
                                ? 'Roundtrip OK'
                                : 'Mismatch'),
                      ],
                    ),
                  ],
                ],
              ),
            ),
          ),
          const SizedBox(height: 14),
          // Processing Logs
          Card(
            child: Padding(
              padding: const EdgeInsets.all(14),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Text(
                        'Recent Processing Logs',
                        style: TextStyle(
                          fontSize: 14,
                          fontWeight: FontWeight.w700,
                          color: sand.textPrimary,
                        ),
                      ),
                      Text(
                        '${_logs.length} entries',
                        style:
                            TextStyle(fontSize: 11.5, color: sand.textSecondary),
                      ),
                    ],
                  ),
                  const SizedBox(height: 10),
                  if (_logs.isEmpty)
                    Text(
                      'No delivery logs recorded yet.',
                      style: TextStyle(fontSize: 12, color: sand.textSecondary),
                    )
                  else
                    ..._logs.take(15).map(
                          (log) => Container(
                            margin: const EdgeInsets.only(bottom: 8),
                            padding: const EdgeInsets.all(10),
                            decoration: BoxDecoration(
                              color: sand.bgSurfaceSecondary,
                              borderRadius: BorderRadius.circular(10),
                              border: Border.all(color: sand.border),
                            ),
                            child: Row(
                              mainAxisAlignment: MainAxisAlignment.spaceBetween,
                              children: [
                                Expanded(
                                  child: Text(
                                    '#${log.notificationId} · ${log.platform.toUpperCase()} · ${statusDisplayName(log.status)}',
                                    style: TextStyle(
                                      fontSize: 12,
                                      fontWeight: FontWeight.w600,
                                      color: sand.textPrimary,
                                    ),
                                  ),
                                ),
                                Text(
                                  '${log.processingTimeMs}ms (wait ${log.queueWaitMs}ms)',
                                  style: TextStyle(
                                    fontSize: 11,
                                    color: sand.textSecondary,
                                  ),
                                ),
                              ],
                            ),
                          ),
                        ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _StatPill extends StatelessWidget {
  final String label;
  final String value;

  const _StatPill({required this.label, required this.value});

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
      decoration: BoxDecoration(
        color: sand.bgSurfaceSecondary,
        borderRadius: BorderRadius.circular(8),
        border: Border.all(color: sand.border),
      ),
      child: Text(
        '$label: $value',
        style: TextStyle(
          fontSize: 11.5,
          fontWeight: FontWeight.w600,
          color: sand.textPrimary,
        ),
      ),
    );
  }
}
