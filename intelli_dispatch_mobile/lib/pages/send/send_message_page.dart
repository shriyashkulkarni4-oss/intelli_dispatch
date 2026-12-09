import 'package:flutter/material.dart';
import '../../models/notification_models.dart';
import '../../state/app_state.dart';
import '../../theme/app_theme.dart';
import '../../utils/platform_meta.dart';

class _AppTile {
  final String id;
  final String name;
  final String tagline;
  final Color headerColor;

  const _AppTile({
    required this.id,
    required this.name,
    required this.tagline,
    required this.headerColor,
  });
}

const _senderApps = [
  _AppTile(
      id: 'whatsapp',
      name: 'WhatsApp',
      tagline: 'End-to-end messaging',
      headerColor: Color(0xFF075E54)),
  _AppTile(
      id: 'telegram',
      name: 'Telegram',
      tagline: 'Cloud messenger',
      headerColor: Color(0xFF229ED9)),
  _AppTile(
      id: 'gmail',
      name: 'Gmail',
      tagline: 'Email workspace',
      headerColor: Color(0xFFC5221F)),
  _AppTile(
      id: 'instagram',
      name: 'Instagram',
      tagline: 'Direct messages',
      headerColor: Color(0xFFDD2A7B)),
  _AppTile(
      id: 'linkedin',
      name: 'LinkedIn',
      tagline: 'Professional network',
      headerColor: Color(0xFF0A66C2)),
  _AppTile(
      id: 'github',
      name: 'GitHub',
      tagline: 'Issues & PRs',
      headerColor: Color(0xFF24292F)),
  _AppTile(
      id: 'x',
      name: 'X',
      tagline: 'Direct messages',
      headerColor: Color(0xFF111111)),
];

class _SentMsg {
  final String platform;
  final String recipientEmail;
  final String message;
  final String time;

  const _SentMsg({
    required this.platform,
    required this.recipientEmail,
    required this.message,
    required this.time,
  });
}

class SendMessagePage extends StatefulWidget {
  final AppState appState;

  const SendMessagePage({super.key, required this.appState});

  @override
  State<SendMessagePage> createState() => _SendMessagePageState();
}

class _SendMessagePageState extends State<SendMessagePage> {
  _AppTile? _activeApp;
  String _appFilter = '';
  String _contactQuery = '';
  List<WorkspaceUserView> _contacts = [];
  WorkspaceUserView? _recipient;
  bool _sending = false;
  String? _sendError;
  final _msgCtrl = TextEditingController();
  final List<_SentMsg> _sentMessages = [];

  @override
  void initState() {
    super.initState();
    _loadContacts();
  }

  @override
  void dispose() {
    _msgCtrl.dispose();
    super.dispose();
  }

  Future<void> _loadContacts() async {
    final email = widget.appState.user?.email;
    if (email == null || email.isEmpty) return;
    try {
      final list = await widget.appState.api.getContactsWithRoles(email);
      if (mounted) setState(() => _contacts = list);
    } catch (_) {}
  }

  Future<void> _sendMessage() async {
    final app = _activeApp;
    final rec = _recipient;
    final text = _msgCtrl.text.trim();
    if (app == null || rec == null || text.isEmpty) return;

    setState(() {
      _sending = true;
      _sendError = null;
    });

    try {
      await widget.appState.api.submitNotification({
        'platform': app.id,
        'sender': widget.appState.user?.name ?? 'User',
        'senderType': 'User',
        'category': 'Direct',
        'message': text,
        'recipientUser': rec.name,
      });

      final now = TimeOfDay.now();
      final ts =
          '${now.hour.toString().padLeft(2, '0')}:${now.minute.toString().padLeft(2, '0')}';

      if (mounted) {
        setState(() {
          _sentMessages.add(_SentMsg(
            platform: app.id,
            recipientEmail: rec.email,
            message: text,
            time: ts,
          ));
          _msgCtrl.clear();
        });
      }
      widget.appState.addLog('Sent ${app.name} message to ${rec.name}');
      await widget.appState.refreshAll(silent: true);
    } catch (e) {
      if (mounted) {
        setState(() => _sendError = e.toString().replaceFirst('Exception: ', ''));
      }
    } finally {
      if (mounted) setState(() => _sending = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    if (_activeApp == null) {
      return _buildAppPicker(context);
    }
    return _buildComposer(context, _activeApp!);
  }

  Widget _buildAppPicker(BuildContext context) {
    final sand = context.sand;
    final q = _appFilter.trim().toLowerCase();
    final apps = _senderApps
        .where((a) =>
            q.isEmpty ||
            a.name.toLowerCase().contains(q) ||
            a.tagline.toLowerCase().contains(q))
        .toList();

    return ListView(
      padding: const EdgeInsets.all(14),
      children: [
        Card(
          child: Padding(
            padding: const EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Choose a Platform App',
                  style: TextStyle(
                    fontSize: 15,
                    fontWeight: FontWeight.w700,
                    color: sand.textPrimary,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  'Pick an app, select a registered contact, and send live messages rated by AI.',
                  style: TextStyle(fontSize: 12, color: sand.textSecondary),
                ),
                const SizedBox(height: 12),
                TextField(
                  onChanged: (v) => setState(() => _appFilter = v),
                  decoration: const InputDecoration(
                    prefixIcon: Icon(Icons.search_rounded, size: 18),
                    hintText: 'Filter apps...',
                    isDense: true,
                  ),
                ),
              ],
            ),
          ),
        ),
        const SizedBox(height: 12),
        GridView.builder(
          shrinkWrap: true,
          physics: const NeverScrollableScrollPhysics(),
          itemCount: apps.length,
          gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
            crossAxisCount: 2,
            mainAxisSpacing: 10,
            crossAxisSpacing: 10,
            childAspectRatio: 1.38,
          ),
          itemBuilder: (context, index) {
            final app = apps[index];
            final meta = PlatformCatalog.of(app.id);
            return Card(
              child: InkWell(
                borderRadius: BorderRadius.circular(14),
                onTap: () {
                  setState(() {
                    _activeApp = app;
                    _sendError = null;
                  });
                  _loadContacts();
                },
                child: Padding(
                  padding: const EdgeInsets.all(14),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Container(
                        width: 38,
                        height: 38,
                        decoration: BoxDecoration(
                          color: app.headerColor,
                          borderRadius: BorderRadius.circular(10),
                        ),
                        child: Icon(meta.icon, color: Colors.white, size: 20),
                      ),
                      Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            app.name,
                            style: TextStyle(
                              fontSize: 14,
                              fontWeight: FontWeight.w700,
                              color: sand.textPrimary,
                            ),
                          ),
                          Text(
                            app.tagline,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                                fontSize: 11, color: sand.textSecondary),
                          ),
                        ],
                      ),
                    ],
                  ),
                ),
              ),
            );
          },
        ),
      ],
    );
  }

  Widget _buildComposer(BuildContext context, _AppTile app) {
    final sand = context.sand;
    final meta = PlatformCatalog.of(app.id);
    final cq = _contactQuery.trim().toLowerCase();
    final filteredContacts = _contacts
        .where((c) =>
            cq.isEmpty ||
            c.name.toLowerCase().contains(cq) ||
            c.email.toLowerCase().contains(cq))
        .toList();

    final thread = _recipient == null
        ? const <_SentMsg>[]
        : _sentMessages
            .where((m) =>
                m.platform == app.id && m.recipientEmail == _recipient!.email)
            .toList();

    return Column(
      children: [
        Container(
          color: app.headerColor,
          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 10),
          child: Row(
            children: [
              IconButton(
                onPressed: () => setState(() => _activeApp = null),
                icon: const Icon(Icons.arrow_back_rounded, color: Colors.white),
              ),
              Icon(meta.icon, color: Colors.white, size: 20),
              const SizedBox(width: 8),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      app.name,
                      style: const TextStyle(
                        color: Colors.white,
                        fontWeight: FontWeight.w700,
                        fontSize: 15,
                      ),
                    ),
                    Text(
                      _recipient != null
                          ? 'To: ${_recipient!.name}'
                          : 'Select a contact below',
                      style: TextStyle(
                        color: Colors.white.withValues(alpha: 0.85),
                        fontSize: 11.5,
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(12, 10, 12, 6),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              TextField(
                onChanged: (v) => setState(() => _contactQuery = v),
                decoration: const InputDecoration(
                  prefixIcon: Icon(Icons.person_search_rounded, size: 18),
                  hintText: 'Search workspace contacts...',
                  isDense: true,
                ),
              ),
              const SizedBox(height: 8),
              SizedBox(
                height: 38,
                child: filteredContacts.isEmpty
                    ? Center(
                        child: Text(
                          'No matching contacts found',
                          style: TextStyle(
                              fontSize: 11.5, color: sand.textSecondary),
                        ),
                      )
                    : ListView.separated(
                        scrollDirection: Axis.horizontal,
                        itemCount: filteredContacts.length,
                        separatorBuilder: (_, __) => const SizedBox(width: 6),
                        itemBuilder: (context, i) {
                          final c = filteredContacts[i];
                          final selected = _recipient?.email == c.email;
                          return ChoiceChip(
                            label: Text(
                              c.assignedRole != 'Auto'
                                  ? '${c.name} (${c.assignedRole})'
                                  : c.name,
                            ),
                            selected: selected,
                            onSelected: (_) => setState(() => _recipient = c),
                            selectedColor: sand.accent,
                            backgroundColor: sand.bgSurfaceSecondary,
                            labelStyle: TextStyle(
                              fontSize: 11.5,
                              fontWeight: FontWeight.w600,
                              color: selected ? Colors.white : sand.textPrimary,
                            ),
                          );
                        },
                      ),
              ),
            ],
          ),
        ),
        if (_sendError != null)
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 12),
            child: Text(
              _sendError!,
              style: TextStyle(fontSize: 12, color: sand.failedText),
            ),
          ),
        Expanded(
          child: thread.isEmpty
              ? Center(
                  child: Text(
                    _recipient == null
                        ? 'Pick a contact above to start messaging'
                        : 'No messages sent to ${_recipient!.name} via ${app.name} yet.',
                    style: TextStyle(fontSize: 12.5, color: sand.textSecondary),
                  ),
                )
              : ListView.builder(
                  padding: const EdgeInsets.all(14),
                  itemCount: thread.length,
                  itemBuilder: (context, i) {
                    final m = thread[i];
                    return Align(
                      alignment: Alignment.centerRight,
                      child: Container(
                        margin: const EdgeInsets.only(bottom: 8),
                        padding: const EdgeInsets.symmetric(
                            horizontal: 12, vertical: 9),
                        constraints: const BoxConstraints(maxWidth: 280),
                        decoration: BoxDecoration(
                          color: app.headerColor,
                          borderRadius: BorderRadius.circular(14),
                        ),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.end,
                          children: [
                            Text(
                              m.message,
                              style: const TextStyle(
                                color: Colors.white,
                                fontSize: 13.5,
                              ),
                            ),
                            const SizedBox(height: 3),
                            Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                Text(
                                  m.time,
                                  style: TextStyle(
                                    fontSize: 10,
                                    color: Colors.white.withValues(alpha: 0.75),
                                  ),
                                ),
                                const SizedBox(width: 4),
                                const Icon(Icons.done_all_rounded,
                                    size: 13, color: Colors.white70),
                              ],
                            ),
                          ],
                        ),
                      ),
                    );
                  },
                ),
        ),
        Container(
          padding: const EdgeInsets.fromLTRB(12, 8, 12, 12),
          decoration: BoxDecoration(
            color: sand.bgSurface,
            border: Border(top: BorderSide(color: sand.border)),
          ),
          child: Row(
            children: [
              Expanded(
                child: TextField(
                  controller: _msgCtrl,
                  minLines: 1,
                  maxLines: 3,
                  decoration: InputDecoration(
                    hintText: _recipient == null
                        ? 'Select a contact first...'
                        : 'Type a ${app.name} message...',
                    isDense: true,
                  ),
                ),
              ),
              const SizedBox(width: 8),
              FilledButton(
                onPressed: (_recipient == null || _sending) ? null : _sendMessage,
                style: FilledButton.styleFrom(
                  backgroundColor: app.headerColor,
                  foregroundColor: Colors.white,
                  padding: const EdgeInsets.all(13),
                  shape: const CircleBorder(),
                ),
                child: _sending
                    ? const SizedBox(
                        width: 18,
                        height: 18,
                        child: CircularProgressIndicator(
                            strokeWidth: 2, color: Colors.white),
                      )
                    : const Icon(Icons.send_rounded, size: 18),
              ),
            ],
          ),
        ),
      ],
    );
  }
}
