import 'package:flutter/material.dart';
import '../../state/app_state.dart';
import '../../theme/app_theme.dart';
import '../../widgets/kpi_card.dart';

const _strategyDetails = {
  'CUSTOM_BINARY_HEAP': (
    short: 'Custom Binary Heap',
    label: 'Custom Binary Heap (Pure Java)',
    complexity: 'Insert O(log N) · Extract-Max O(log N) · Floyd Build O(N)',
    note: 'Hand-written siftUp/siftDown array-backed max-heap.',
  ),
  'HEAP_PRIORITY_QUEUE': (
    short: 'Java PriorityQueue',
    label: 'Java PriorityQueue (Binary Heap)',
    complexity: 'Insert O(log N) · Extract-Max O(log N)',
    note: 'JDK standard library binary heap baseline.',
  ),
  'SORTED_LIST': (
    short: 'Sorted List',
    label: 'Sorted List (Binary Search + Shift)',
    complexity: 'Insert O(N) · Extract-Max O(1)',
    note: 'Maintains sorted ArrayList; degrades quadratically on bursts.',
  ),
  'FIFO': (
    short: 'FIFO Queue',
    label: 'FIFO Queue (ArrayDeque)',
    complexity: 'Insert O(1) · Dequeue O(1)',
    note: 'Strict arrival order; ignores priority score & deadline.',
  ),
};

class QueueMonitorPage extends StatefulWidget {
  final AppState appState;

  const QueueMonitorPage({super.key, required this.appState});

  @override
  State<QueueMonitorPage> createState() => _QueueMonitorPageState();
}

class _QueueMonitorPageState extends State<QueueMonitorPage> {
  final _workersCtrl = TextEditingController();
  final _batchCtrl = TextEditingController();
  final _retriesCtrl = TextEditingController();
  final _failRateCtrl = TextEditingController();
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    _syncFields();
  }

  void _syncFields() {
    final cfg = widget.appState.deliveryConfig;
    _workersCtrl.text = '${cfg?.workerCount ?? 4}';
    _batchCtrl.text = '${cfg?.batchSize ?? 100}';
    _retriesCtrl.text = '${cfg?.maxRetries ?? 3}';
    _failRateCtrl.text = '${cfg?.failureRate ?? 0.0}';
  }

  @override
  void dispose() {
    _workersCtrl.dispose();
    _batchCtrl.dispose();
    _retriesCtrl.dispose();
    _failRateCtrl.dispose();
    super.dispose();
  }

  Future<void> _saveConfig() async {
    setState(() => _saving = true);
    try {
      await widget.appState.api.updateDeliveryConfig({
        'workerCount': int.tryParse(_workersCtrl.text) ?? 4,
        'batchSize': int.tryParse(_batchCtrl.text) ?? 100,
        'maxRetries': int.tryParse(_retriesCtrl.text) ?? 3,
        'failureRate': double.tryParse(_failRateCtrl.text) ?? 0.0,
      });
      widget.appState.addLog('Updated worker pool config');
      await widget.appState.refreshAll();
    } finally {
      if (mounted) setState(() => _saving = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    final state = widget.appState;
    final qs = state.queueStatus;
    final cfg = state.deliveryConfig;
    final activeKey = qs?.activeStrategy ?? 'CUSTOM_BINARY_HEAP';
    final activeShort = _strategyDetails[activeKey]?.short ?? activeKey;

    return RefreshIndicator(
      color: sand.accent,
      onRefresh: () => state.refreshAll(),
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
                label: 'Active Strategy',
                value: activeShort,
                description: 'Live Stage 5 scheduler',
                icon: Icons.layers_rounded,
              ),
              KpiCard(
                label: 'Queue Depth',
                value: '${qs?.queuedCount ?? 0}',
                description: 'Max observed: ${qs?.maxObservedSize ?? 0}',
                icon: Icons.arrow_circle_up_rounded,
              ),
              KpiCard(
                label: 'Enq / Deq',
                value: '${qs?.totalEnqueued ?? 0} / ${qs?.totalDequeued ?? 0}',
                description: 'Auto-dispatched live',
                icon: Icons.timeline_rounded,
              ),
              KpiCard(
                label: 'Worker Pool',
                value: '${cfg?.workerCount ?? 4} threads',
                description: 'Batch size: ${cfg?.batchSize ?? 100}',
                icon: Icons.memory_rounded,
              ),
            ],
          ),
          const SizedBox(height: 14),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(14),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Expanded(
                        child: Text(
                          'Select DAA Queue Strategy',
                          style: TextStyle(
                            fontSize: 14,
                            fontWeight: FontWeight.w700,
                            color: sand.textPrimary,
                          ),
                        ),
                      ),
                      OutlinedButton(
                        onPressed: () async {
                          await state.api.simulateAll(count: 3);
                          state.addLog('Simulated 18 events across 6 platforms');
                          await state.refreshAll();
                        },
                        style: OutlinedButton.styleFrom(
                          foregroundColor: sand.textPrimary,
                          side: BorderSide(color: sand.border),
                          padding: const EdgeInsets.symmetric(
                              horizontal: 8, vertical: 6),
                        ),
                        child: const Text('Simulate',
                            style: TextStyle(fontSize: 12)),
                      ),
                      const SizedBox(width: 6),
                      OutlinedButton(
                        onPressed: () async {
                          await state.api.enqueuePrioritized();
                          await state.refreshAll();
                        },
                        style: OutlinedButton.styleFrom(
                          foregroundColor: sand.textPrimary,
                          side: BorderSide(color: sand.border),
                          padding: const EdgeInsets.symmetric(
                              horizontal: 10, vertical: 6),
                        ),
                        child: const Text('Enqueue',
                            style: TextStyle(fontSize: 12)),
                      ),
                      const SizedBox(width: 6),
                      FilledButton.icon(
                        onPressed: () => state.dispatchAll(),
                        icon: const Icon(Icons.play_arrow_rounded, size: 16),
                        label: const Text('Dispatch',
                            style: TextStyle(fontSize: 12)),
                        style: FilledButton.styleFrom(
                          backgroundColor: sand.accent,
                          foregroundColor: Colors.white,
                          padding: const EdgeInsets.symmetric(
                              horizontal: 10, vertical: 6),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  ...(qs?.availableStrategies ?? _strategyDetails.keys.toList())
                      .map((key) {
                    final info = _strategyDetails[key];
                    final active = activeKey == key;
                    return Padding(
                      padding: const EdgeInsets.only(bottom: 8),
                      child: InkWell(
                        borderRadius: BorderRadius.circular(10),
                        onTap: () => state.switchStrategy(key),
                        child: Container(
                          width: double.infinity,
                          padding: const EdgeInsets.all(12),
                          decoration: BoxDecoration(
                            color: active
                                ? sand.accent.withValues(alpha: 0.12)
                                : sand.bgSurfaceSecondary,
                            borderRadius: BorderRadius.circular(10),
                            border: Border.all(
                              color: active ? sand.accent : sand.border,
                              width: active ? 1.5 : 1,
                            ),
                          ),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Row(
                                mainAxisAlignment:
                                    MainAxisAlignment.spaceBetween,
                                children: [
                                  Expanded(
                                    child: Text(
                                      info?.label ?? key,
                                      style: TextStyle(
                                        fontSize: 12.5,
                                        fontWeight: FontWeight.w700,
                                        color: sand.textPrimary,
                                      ),
                                    ),
                                  ),
                                  if (active)
                                    Text(
                                      'ACTIVE',
                                      style: TextStyle(
                                        fontSize: 10,
                                        fontWeight: FontWeight.w800,
                                        color: sand.accent,
                                      ),
                                    ),
                                ],
                              ),
                              if (info != null) ...[
                                const SizedBox(height: 3),
                                Text(
                                  info.complexity,
                                  style: TextStyle(
                                    fontSize: 11,
                                    fontWeight: FontWeight.w600,
                                    color: sand.accent,
                                  ),
                                ),
                                const SizedBox(height: 2),
                                Text(
                                  info.note,
                                  style: TextStyle(
                                    fontSize: 11,
                                    color: sand.textSecondary,
                                  ),
                                ),
                              ],
                            ],
                          ),
                        ),
                      ),
                    );
                  }),
                ],
              ),
            ),
          ),
          const SizedBox(height: 14),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(14),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Worker Pool Configuration',
                    style: TextStyle(
                      fontSize: 14,
                      fontWeight: FontWeight.w700,
                      color: sand.textPrimary,
                    ),
                  ),
                  const SizedBox(height: 12),
                  Row(
                    children: [
                      Expanded(
                        child: TextField(
                          controller: _workersCtrl,
                          keyboardType: TextInputType.number,
                          decoration:
                              const InputDecoration(labelText: 'Workers'),
                        ),
                      ),
                      const SizedBox(width: 10),
                      Expanded(
                        child: TextField(
                          controller: _batchCtrl,
                          keyboardType: TextInputType.number,
                          decoration:
                              const InputDecoration(labelText: 'Batch Size'),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 10),
                  Row(
                    children: [
                      Expanded(
                        child: TextField(
                          controller: _retriesCtrl,
                          keyboardType: TextInputType.number,
                          decoration:
                              const InputDecoration(labelText: 'Max Retries'),
                        ),
                      ),
                      const SizedBox(width: 10),
                      Expanded(
                        child: TextField(
                          controller: _failRateCtrl,
                          keyboardType: const TextInputType.numberWithOptions(
                              decimal: true),
                          decoration: const InputDecoration(
                              labelText: 'Failure Rate (0-1)'),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  SizedBox(
                    width: double.infinity,
                    child: FilledButton.icon(
                      onPressed: _saving ? null : _saveConfig,
                      icon: const Icon(Icons.save_rounded, size: 16),
                      label: Text(_saving ? 'Saving...' : 'Save Worker Config'),
                      style: FilledButton.styleFrom(
                        backgroundColor: sand.accent,
                        foregroundColor: Colors.white,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
          if (state.liveLogs.isNotEmpty) ...[
            const SizedBox(height: 14),
            Card(
              child: Padding(
                padding: const EdgeInsets.all(14),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Recent Activity Log',
                      style: TextStyle(
                        fontSize: 14,
                        fontWeight: FontWeight.w700,
                        color: sand.textPrimary,
                      ),
                    ),
                    const SizedBox(height: 8),
                    ...state.liveLogs.take(10).map(
                          (log) => Padding(
                            padding: const EdgeInsets.only(bottom: 4),
                            child: Text(
                              '[${log.timestamp}] ${log.message}',
                              style: TextStyle(
                                fontSize: 11.5,
                                fontFamily: 'monospace',
                                color: sand.textSecondary,
                              ),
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
  }
}
