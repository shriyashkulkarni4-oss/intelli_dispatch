import 'package:flutter/material.dart';
import '../../state/app_state.dart';
import '../../theme/app_theme.dart';
import '../../utils/platform_meta.dart';

const _defaultWeights = {
  'gmail': 8,
  'linkedin': 6,
  'github': 5,
  'whatsapp': 2,
  'telegram': 0,
  'x': -3,
  'instagram': -5,
};

class SettingsPage extends StatefulWidget {
  final AppState appState;

  const SettingsPage({super.key, required this.appState});

  @override
  State<SettingsPage> createState() => _SettingsPageState();
}

class _SettingsPageState extends State<SettingsPage> {
  late double _busyThreshold;
  late double _focusThreshold;
  late double _dndThreshold;
  late TextEditingController _noteCtrl;
  final _vipCtrl = TextEditingController();
  late List<String> _vips;
  late Map<String, int> _weights;

  late String _aiProvider;
  late TextEditingController _aiModelCtrl;
  final _aiKeyCtrl = TextEditingController();
  final _fbUrlCtrl = TextEditingController();
  final _fbTokenCtrl = TextEditingController();
  late TextEditingController _serverUrlCtrl;

  String? _statusMsg;

  @override
  void initState() {
    super.initState();
    final av = widget.appState.availability;
    _busyThreshold = (av?.busyThreshold ?? 58).toDouble();
    _focusThreshold = (av?.focusThreshold ?? 70).toDouble();
    _dndThreshold = (av?.dndThreshold ?? 88).toDouble();
    _noteCtrl = TextEditingController(text: av?.statusNote ?? '');
    _vips = List<String>.from(av?.vipSenders ?? const []);
    _weights = {..._defaultWeights, ...(av?.platformWeights ?? const {})};

    final integ = widget.appState.integrations;
    _aiProvider = integ?.aiProvider ?? 'gemini';
    _aiModelCtrl =
        TextEditingController(text: integ?.aiModel ?? 'gemini-2.5-flash');
    _serverUrlCtrl = TextEditingController(text: widget.appState.baseUrl);
  }

  @override
  void dispose() {
    _noteCtrl.dispose();
    _vipCtrl.dispose();
    _aiModelCtrl.dispose();
    _aiKeyCtrl.dispose();
    _fbUrlCtrl.dispose();
    _fbTokenCtrl.dispose();
    _serverUrlCtrl.dispose();
    super.dispose();
  }

  void _showNotice(String msg) {
    setState(() => _statusMsg = msg);
    Future.delayed(const Duration(seconds: 3), () {
      if (mounted) setState(() => _statusMsg = null);
    });
  }

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    final state = widget.appState;
    final integ = state.integrations;

    return Scaffold(
      appBar: AppBar(
        title: const Text('Settings',
            style: TextStyle(fontWeight: FontWeight.w700, fontSize: 17)),
        bottom: PreferredSize(
          preferredSize: const Size.fromHeight(1),
          child: Container(height: 1, color: sand.border),
        ),
      ),
      body: ListView(
        padding: const EdgeInsets.all(14),
        children: [
          if (_statusMsg != null) ...[
            Container(
              padding: const EdgeInsets.all(12),
              margin: const EdgeInsets.only(bottom: 12),
              decoration: BoxDecoration(
                color: sand.successBg,
                borderRadius: BorderRadius.circular(12),
                border:
                    Border.all(color: sand.successText.withValues(alpha: 0.3)),
              ),
              child: Text(
                _statusMsg!,
                style: TextStyle(
                  fontSize: 12.5,
                  fontWeight: FontWeight.w600,
                  color: sand.successText,
                ),
              ),
            ),
          ],

          // Availability & VIP Rules
          Card(
            child: Padding(
              padding: const EdgeInsets.all(14),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Availability & VIP Prioritization Rules',
                    style: TextStyle(
                      fontSize: 14,
                      fontWeight: FontWeight.w700,
                      color: sand.textPrimary,
                    ),
                  ),
                  const SizedBox(height: 12),
                  TextField(
                    controller: _noteCtrl,
                    decoration: const InputDecoration(
                      labelText: 'Availability Note',
                      hintText: 'e.g. Studying for DAA exam',
                    ),
                  ),
                  const SizedBox(height: 12),
                  _ThresholdSlider(
                    label: 'Busy Threshold',
                    value: _busyThreshold,
                    onChanged: (v) => setState(() => _busyThreshold = v),
                  ),
                  _ThresholdSlider(
                    label: 'Focus Mode Threshold',
                    value: _focusThreshold,
                    onChanged: (v) => setState(() => _focusThreshold = v),
                  ),
                  _ThresholdSlider(
                    label: 'DND Threshold',
                    value: _dndThreshold,
                    onChanged: (v) => setState(() => _dndThreshold = v),
                  ),
                  const SizedBox(height: 8),
                  Row(
                    children: [
                      Expanded(
                        child: TextField(
                          controller: _vipCtrl,
                          decoration: const InputDecoration(
                            labelText: 'Add VIP Sender',
                            isDense: true,
                          ),
                        ),
                      ),
                      const SizedBox(width: 8),
                      FilledButton(
                        onPressed: () {
                          final v = _vipCtrl.text.trim();
                          if (v.isNotEmpty && !_vips.contains(v)) {
                            setState(() {
                              _vips.add(v);
                              _vipCtrl.clear();
                            });
                          }
                        },
                        style: FilledButton.styleFrom(
                          backgroundColor: sand.accent,
                          foregroundColor: Colors.white,
                        ),
                        child: const Text('Add'),
                      ),
                    ],
                  ),
                  if (_vips.isNotEmpty) ...[
                    const SizedBox(height: 8),
                    Wrap(
                      spacing: 6,
                      runSpacing: 6,
                      children: _vips
                          .map((vip) => Chip(
                                label: Text(vip,
                                    style: const TextStyle(fontSize: 11.5)),
                                onDeleted: () =>
                                    setState(() => _vips.remove(vip)),
                                visualDensity: VisualDensity.compact,
                              ))
                          .toList(),
                    ),
                  ],
                  const SizedBox(height: 12),
                  SizedBox(
                    width: double.infinity,
                    child: FilledButton.icon(
                      onPressed: () async {
                        await state.updateAvailability({
                          'busyThreshold': _busyThreshold.round(),
                          'focusThreshold': _focusThreshold.round(),
                          'dndThreshold': _dndThreshold.round(),
                          'statusNote': _noteCtrl.text.trim(),
                          'vipSenders': _vips,
                        });
                        _showNotice('Availability & VIP rules saved.');
                      },
                      icon: const Icon(Icons.save_rounded, size: 16),
                      label: const Text('Save Rules'),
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

          const SizedBox(height: 14),

          // Platform Weightages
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
                        'Platform Weightages (-10 to +15)',
                        style: TextStyle(
                          fontSize: 14,
                          fontWeight: FontWeight.w700,
                          color: sand.textPrimary,
                        ),
                      ),
                      TextButton(
                        onPressed: () async {
                          setState(() => _weights = {..._defaultWeights});
                          await state.updateAvailability(
                              {'platformWeights': _weights});
                          _showNotice('Platform weights reset to defaults.');
                        },
                        child: const Text('Reset'),
                      ),
                    ],
                  ),
                  ..._weights.keys.map((k) {
                    final meta = PlatformCatalog.of(k);
                    final val = _weights[k] ?? 0;
                    return Column(
                      children: [
                        Row(
                          mainAxisAlignment: MainAxisAlignment.spaceBetween,
                          children: [
                            Text(meta.label,
                                style: TextStyle(
                                    fontSize: 12.5, color: sand.textPrimary)),
                            Text('${val >= 0 ? '+' : ''}$val pts',
                                style: TextStyle(
                                    fontSize: 12,
                                    fontWeight: FontWeight.w700,
                                    color: sand.accent)),
                          ],
                        ),
                        Slider(
                          value: val.toDouble(),
                          min: -10,
                          max: 15,
                          divisions: 25,
                          activeColor: sand.accent,
                          onChanged: (v) =>
                              setState(() => _weights[k] = v.round()),
                        ),
                      ],
                    );
                  }),
                  SizedBox(
                    width: double.infinity,
                    child: FilledButton(
                      onPressed: () async {
                        await state
                            .updateAvailability({'platformWeights': _weights});
                        _showNotice('Platform weightages saved.');
                      },
                      style: FilledButton.styleFrom(
                        backgroundColor: sand.accent,
                        foregroundColor: Colors.white,
                      ),
                      child: const Text('Save Weightages'),
                    ),
                  ),
                ],
              ),
            ),
          ),

          const SizedBox(height: 14),

          // AI & Firebase Integrations
          Card(
            child: Padding(
              padding: const EdgeInsets.all(14),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'AI Rating & Firebase Integrations',
                    style: TextStyle(
                      fontSize: 14,
                      fontWeight: FontWeight.w700,
                      color: sand.textPrimary,
                    ),
                  ),
                  const SizedBox(height: 6),
                  Wrap(
                    spacing: 8,
                    runSpacing: 6,
                    children: [
                      _StatusTag(
                        label:
                            'AI: ${integ?.aiConfigured == true ? 'Connected (${integ?.aiProvider})' : 'Fallback'}',
                        ok: integ?.aiConfigured == true,
                      ),
                      _StatusTag(
                        label:
                            'Firebase: ${integ?.firebaseConfigured == true ? 'Connected' : 'Off'}',
                        ok: integ?.firebaseConfigured == true,
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  DropdownButtonFormField<String>(
                    initialValue: _aiProvider,
                    decoration: const InputDecoration(labelText: 'AI Provider'),
                    items: const [
                      DropdownMenuItem(value: 'gemini', child: Text('gemini')),
                      DropdownMenuItem(value: 'openai', child: Text('openai')),
                      DropdownMenuItem(value: 'groq', child: Text('groq')),
                    ],
                    onChanged: (v) {
                      if (v != null) setState(() => _aiProvider = v);
                    },
                  ),
                  const SizedBox(height: 10),
                  TextField(
                    controller: _aiModelCtrl,
                    decoration: const InputDecoration(labelText: 'AI Model'),
                  ),
                  const SizedBox(height: 10),
                  TextField(
                    controller: _aiKeyCtrl,
                    obscureText: true,
                    decoration: const InputDecoration(
                        labelText: 'AI API Key (optional override)'),
                  ),
                  const SizedBox(height: 10),
                  TextField(
                    controller: _fbUrlCtrl,
                    decoration: const InputDecoration(
                        labelText: 'Firebase RTDB URL (optional override)'),
                  ),
                  const SizedBox(height: 10),
                  TextField(
                    controller: _fbTokenCtrl,
                    obscureText: true,
                    decoration: const InputDecoration(
                        labelText: 'Firebase Auth Token (optional)'),
                  ),
                  const SizedBox(height: 12),
                  SizedBox(
                    width: double.infinity,
                    child: FilledButton(
                      onPressed: () async {
                        await state.api.updateSystemIntegrations({
                          'aiProvider': _aiProvider,
                          'aiModel': _aiModelCtrl.text.trim(),
                          if (_aiKeyCtrl.text.trim().isNotEmpty)
                            'aiApiKey': _aiKeyCtrl.text.trim(),
                          if (_fbUrlCtrl.text.trim().isNotEmpty)
                            'firebaseDatabaseUrl': _fbUrlCtrl.text.trim(),
                          if (_fbTokenCtrl.text.trim().isNotEmpty)
                            'firebaseAuthToken': _fbTokenCtrl.text.trim(),
                        });
                        _aiKeyCtrl.clear();
                        _fbUrlCtrl.clear();
                        _fbTokenCtrl.clear();
                        await state.refreshAll();
                        _showNotice('Integration settings applied.');
                      },
                      style: FilledButton.styleFrom(
                        backgroundColor: sand.accent,
                        foregroundColor: Colors.white,
                      ),
                      child: const Text('Apply Integrations'),
                    ),
                  ),
                ],
              ),
            ),
          ),

          const SizedBox(height: 14),

          // Backend Server & Appearance
          Card(
            child: Padding(
              padding: const EdgeInsets.all(14),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'App & Server Connection',
                    style: TextStyle(
                      fontSize: 14,
                      fontWeight: FontWeight.w700,
                      color: sand.textPrimary,
                    ),
                  ),
                  const SizedBox(height: 10),
                  Row(
                    children: [
                      Expanded(
                        child: TextField(
                          controller: _serverUrlCtrl,
                          decoration: const InputDecoration(
                              labelText: 'Backend Base URL'),
                        ),
                      ),
                      const SizedBox(width: 8),
                      FilledButton(
                        onPressed: () async {
                          await state.setBaseUrl(_serverUrlCtrl.text);
                          _showNotice('Backend URL updated.');
                        },
                        style: FilledButton.styleFrom(
                          backgroundColor: sand.accent,
                          foregroundColor: Colors.white,
                        ),
                        child: const Text('Save'),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  SwitchListTile(
                    contentPadding: EdgeInsets.zero,
                    title: Text('Dark Mode (Espresso)',
                        style: TextStyle(
                            fontSize: 13.5, color: sand.textPrimary)),
                    value: state.themeMode == ThemeMode.dark,
                    activeThumbColor: sand.accent,
                    onChanged: (_) => state.toggleTheme(),
                  ),
                  const Divider(),
                  SizedBox(
                    width: double.infinity,
                    child: OutlinedButton.icon(
                      onPressed: () async {
                        await state.clearAllNotifications();
                        _showNotice('All notifications cleared.');
                      },
                      icon: Icon(Icons.delete_forever_rounded,
                          color: sand.failedText),
                      label: Text('Clear All Notifications',
                          style: TextStyle(color: sand.failedText)),
                      style: OutlinedButton.styleFrom(
                        side: BorderSide(
                            color: sand.failedText.withValues(alpha: 0.4)),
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

class _ThresholdSlider extends StatelessWidget {
  final String label;
  final double value;
  final ValueChanged<double> onChanged;

  const _ThresholdSlider({
    required this.label,
    required this.value,
    required this.onChanged,
  });

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    return Column(
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Text(label, style: TextStyle(fontSize: 12, color: sand.textPrimary)),
            Text('${value.round()} pts',
                style: TextStyle(
                    fontSize: 12,
                    fontWeight: FontWeight.w700,
                    color: sand.accent)),
          ],
        ),
        Slider(
          value: value.clamp(0, 100),
          min: 0,
          max: 100,
          divisions: 100,
          activeColor: sand.accent,
          onChanged: onChanged,
        ),
      ],
    );
  }
}

class _StatusTag extends StatelessWidget {
  final String label;
  final bool ok;

  const _StatusTag({required this.label, required this.ok});

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
      decoration: BoxDecoration(
        color: ok ? sand.successBg : sand.pendingBg,
        borderRadius: BorderRadius.circular(999),
      ),
      child: Text(
        label,
        style: TextStyle(
          fontSize: 11,
          fontWeight: FontWeight.w700,
          color: ok ? sand.successText : sand.pendingText,
        ),
      ),
    );
  }
}
