import 'package:flutter/material.dart';
import '../../models/notification_models.dart';
import '../../state/app_state.dart';
import '../../theme/app_theme.dart';

const _benchmarkModules = [
  ('QUEUE', 'Unit I: Queue Operations (Insert + Drain)'),
  ('PIPELINE_BATCH', 'Stage 11: Concurrent Batch + Worker Pool'),
  ('BULK_SORT', 'Unit II: MergeSort vs Heap Inserts vs BuildHeap'),
  ('INVERSION_COUNT', 'Unit II: Priority Inversion Counting O(n log n)'),
  ('TOP_K', 'Unit II: Quickselect Top-K vs Heap Top-K'),
  ('EDF', 'Unit IV: Earliest Deadline First (Greedy)'),
  ('SLOT_COLORING', 'Unit IV: Conflict-Free Slot Backtracking'),
  ('KNAPSACK', 'Unit III: 0/1 Knapsack DP vs Greedy Ratio'),
  ('WORKER_FLOW', 'Unit V: Ford-Fulkerson Max-Flow Assignment'),
  ('HUFFMAN', 'Unit IV: Huffman Log Compression'),
];

const _strategies = [
  'CUSTOM_BINARY_HEAP',
  'HEAP_PRIORITY_QUEUE',
  'SORTED_LIST',
  'FIFO',
  'MERGE_SORT',
  'QUICKSELECT',
];

const _workloads = [
  ('RANDOM', 'RANDOM (Average Case)'),
  ('ASCENDING', 'ASCENDING (Best/Worst Edge)'),
  ('DESCENDING', 'DESCENDING (Adversarial)'),
  ('CLUSTERED', 'CLUSTERED (Tie Heavy)'),
];

const _sizes = [
  (25, '25 (Slot Coloring small)'),
  (500, '500 (Knapsack / Slot)'),
  (10000, '10,000'),
  (50000, '50,000'),
  (100000, '100,000'),
  (500000, '500,000'),
];

class BenchmarkLabPage extends StatefulWidget {
  final AppState appState;

  const BenchmarkLabPage({super.key, required this.appState});

  @override
  State<BenchmarkLabPage> createState() => _BenchmarkLabPageState();
}

class _BenchmarkLabPageState extends State<BenchmarkLabPage> {
  String _module = 'QUEUE';
  String _strategy = 'CUSTOM_BINARY_HEAP';
  String _workload = 'RANDOM';
  int _n = 50000;
  final _batchCtrl = TextEditingController(text: '500');
  final _workersCtrl = TextEditingController(text: '4');
  final _timeoutCtrl = TextEditingController(text: '3000');

  bool _running = false;
  String? _error;
  final List<BenchmarkResponse> _results = [];

  @override
  void dispose() {
    _batchCtrl.dispose();
    _workersCtrl.dispose();
    _timeoutCtrl.dispose();
    super.dispose();
  }

  Future<void> _run() async {
    setState(() {
      _running = true;
      _error = null;
    });
    try {
      final res = await widget.appState.api.runBenchmark({
        'module': _module,
        'strategy': _strategy,
        'workload': _workload,
        'n': _n,
        'batchSize': int.tryParse(_batchCtrl.text) ?? 500,
        'workers': int.tryParse(_workersCtrl.text) ?? 4,
        'warmupRuns': 1,
        'measuredRuns': 3,
        'timeoutMs': int.tryParse(_timeoutCtrl.text) ?? 3000,
      });
      if (mounted) {
        setState(() => _results.insert(0, res));
      }
    } catch (e) {
      if (mounted) {
        setState(() => _error = e.toString().replaceFirst('Exception: ', ''));
      }
    } finally {
      if (mounted) setState(() => _running = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;

    return ListView(
      padding: const EdgeInsets.all(14),
      children: [
        Card(
          child: Padding(
            padding: const EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Icon(Icons.science_rounded, size: 18, color: sand.accent),
                    const SizedBox(width: 8),
                    Expanded(
                      child: Text(
                        'Live Java DAA Benchmark Runner',
                        style: TextStyle(
                          fontSize: 14.5,
                          fontWeight: FontWeight.w700,
                          color: sand.textPrimary,
                        ),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 12),
                _LabeledDropdown<String>(
                  label: 'DAA Module',
                  value: _module,
                  items: _benchmarkModules
                      .map((m) => DropdownMenuItem(
                            value: m.$1,
                            child: Text(m.$2, overflow: TextOverflow.ellipsis),
                          ))
                      .toList(),
                  onChanged: (v) => setState(() => _module = v),
                ),
                const SizedBox(height: 10),
                _LabeledDropdown<String>(
                  label: 'Strategy',
                  value: _strategy,
                  items: _strategies
                      .map((s) => DropdownMenuItem(value: s, child: Text(s)))
                      .toList(),
                  onChanged: (v) => setState(() => _strategy = v),
                ),
                const SizedBox(height: 10),
                Row(
                  children: [
                    Expanded(
                      child: _LabeledDropdown<String>(
                        label: 'Workload Case',
                        value: _workload,
                        items: _workloads
                            .map((w) => DropdownMenuItem(
                                  value: w.$1,
                                  child: Text(w.$2,
                                      overflow: TextOverflow.ellipsis),
                                ))
                            .toList(),
                        onChanged: (v) => setState(() => _workload = v),
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: _LabeledDropdown<int>(
                        label: 'Input Size (N)',
                        value: _n,
                        items: _sizes
                            .map((s) => DropdownMenuItem(
                                  value: s.$1,
                                  child: Text(s.$2,
                                      overflow: TextOverflow.ellipsis),
                                ))
                            .toList(),
                        onChanged: (v) => setState(() => _n = v),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 10),
                Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: _batchCtrl,
                        keyboardType: TextInputType.number,
                        decoration:
                            const InputDecoration(labelText: 'Batch Size'),
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: TextField(
                        controller: _workersCtrl,
                        keyboardType: TextInputType.number,
                        decoration: const InputDecoration(labelText: 'Workers'),
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: TextField(
                        controller: _timeoutCtrl,
                        keyboardType: TextInputType.number,
                        decoration:
                            const InputDecoration(labelText: 'Timeout (ms)'),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 14),
                SizedBox(
                  width: double.infinity,
                  child: FilledButton.icon(
                    onPressed: _running ? null : _run,
                    icon: _running
                        ? const SizedBox(
                            width: 16,
                            height: 16,
                            child: CircularProgressIndicator(
                                strokeWidth: 2, color: Colors.white),
                          )
                        : const Icon(Icons.play_arrow_rounded, size: 18),
                    label: Text(
                      _running ? 'Running on JVM...' : 'Run Live Benchmark',
                      style: const TextStyle(fontWeight: FontWeight.w700),
                    ),
                    style: FilledButton.styleFrom(
                      backgroundColor: sand.accent,
                      foregroundColor: Colors.white,
                      padding: const EdgeInsets.symmetric(vertical: 12),
                    ),
                  ),
                ),
                if (_error != null) ...[
                  const SizedBox(height: 10),
                  Text(_error!,
                      style: TextStyle(fontSize: 12, color: sand.failedText)),
                ],
              ],
            ),
          ),
        ),
        const SizedBox(height: 14),
        if (_results.isEmpty)
          Card(
            child: Padding(
              padding: const EdgeInsets.all(24),
              child: Center(
                child: Text(
                  'Configure a DAA module above and tap Run Live Benchmark to measure JVM timings.',
                  textAlign: TextAlign.center,
                  style: TextStyle(fontSize: 12.5, color: sand.textSecondary),
                ),
              ),
            ),
          )
        else
          ..._results.map((r) => Padding(
                padding: const EdgeInsets.only(bottom: 10),
                child: Card(
                  child: Padding(
                    padding: const EdgeInsets.all(14),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          mainAxisAlignment: MainAxisAlignment.spaceBetween,
                          children: [
                            Expanded(
                              child: Text(
                                '${r.module} · ${r.strategy}',
                                style: TextStyle(
                                  fontSize: 13.5,
                                  fontWeight: FontWeight.w700,
                                  color: sand.textPrimary,
                                ),
                              ),
                            ),
                            Container(
                              padding: const EdgeInsets.symmetric(
                                  horizontal: 8, vertical: 3),
                              decoration: BoxDecoration(
                                color: r.status == 'COMPLETED'
                                    ? sand.successBg
                                    : sand.failedBg,
                                borderRadius: BorderRadius.circular(999),
                              ),
                              child: Text(
                                r.status,
                                style: TextStyle(
                                  fontSize: 10.5,
                                  fontWeight: FontWeight.w700,
                                  color: r.status == 'COMPLETED'
                                      ? sand.successText
                                      : sand.failedText,
                                ),
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 6),
                        Text(
                          'N = ${r.n} · Workload: ${r.workload} · ${r.warmupRuns} warmup + ${r.measuredRuns} runs',
                          style: TextStyle(
                              fontSize: 11.5, color: sand.textSecondary),
                        ),
                        const SizedBox(height: 10),
                        Row(
                          children: [
                            Expanded(
                              child: _BenchMetric(
                                label: 'Mean Time',
                                value:
                                    '${r.meanTimeMs.toStringAsFixed(2)} ms (±${r.stdevTimeMs.toStringAsFixed(2)})',
                              ),
                            ),
                            Expanded(
                              child: _BenchMetric(
                                label: 'Throughput',
                                value:
                                    '${r.meanThroughputPerSec.round()} ops/s',
                              ),
                            ),
                          ],
                        ),
                      ],
                    ),
                  ),
                ),
              )),
      ],
    );
  }
}

class _LabeledDropdown<T> extends StatelessWidget {
  final String label;
  final T value;
  final List<DropdownMenuItem<T>> items;
  final ValueChanged<T> onChanged;

  const _LabeledDropdown({
    required this.label,
    required this.value,
    required this.items,
    required this.onChanged,
  });

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          label,
          style: TextStyle(
            fontSize: 11.5,
            fontWeight: FontWeight.w600,
            color: sand.textSecondary,
          ),
        ),
        const SizedBox(height: 4),
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 10),
          decoration: BoxDecoration(
            color: sand.bgSurfaceSecondary,
            borderRadius: BorderRadius.circular(10),
            border: Border.all(color: sand.border),
          ),
          child: DropdownButtonHideUnderline(
            child: DropdownButton<T>(
              value: value,
              isExpanded: true,
              dropdownColor: sand.bgSurface,
              style: TextStyle(fontSize: 12.5, color: sand.textPrimary),
              items: items,
              onChanged: (v) {
                if (v != null) onChanged(v);
              },
            ),
          ),
        ),
      ],
    );
  }
}

class _BenchMetric extends StatelessWidget {
  final String label;
  final String value;

  const _BenchMetric({required this.label, required this.value});

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(label, style: TextStyle(fontSize: 10.5, color: sand.textSecondary)),
        Text(
          value,
          style: TextStyle(
            fontSize: 12.5,
            fontWeight: FontWeight.w700,
            color: sand.accent,
          ),
        ),
      ],
    );
  }
}
