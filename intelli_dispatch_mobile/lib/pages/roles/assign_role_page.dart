import 'package:flutter/material.dart';
import '../../models/notification_models.dart';
import '../../state/app_state.dart';
import '../../theme/app_theme.dart';

const _assignableRoles = [
  ('Auto', 'Auto (Default)'),
  ('VIP', 'VIP'),
  ('Professor', 'Professor'),
  ('Family', 'Family Member'),
  ('Manager', 'Manager'),
  ('Client', 'Client'),
  ('Recruiter', 'Recruiter'),
  ('Friend', 'Friend'),
];

class AssignRolePage extends StatefulWidget {
  final AppState appState;

  const AssignRolePage({super.key, required this.appState});

  @override
  State<AssignRolePage> createState() => _AssignRolePageState();
}

class _AssignRolePageState extends State<AssignRolePage> {
  List<WorkspaceUserView> _contacts = [];
  bool _loading = true;
  String? _notice;

  @override
  void initState() {
    super.initState();
    _loadContacts();
  }

  Future<void> _loadContacts() async {
    final email = widget.appState.user?.email;
    if (email == null || email.isEmpty) return;
    setState(() => _loading = true);
    try {
      final list = await widget.appState.api.getContactsWithRoles(email);
      if (mounted) setState(() => _contacts = list);
    } catch (_) {} finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _assignRole(WorkspaceUserView contact, String role) async {
    final ownerEmail = widget.appState.user?.email;
    if (ownerEmail == null || ownerEmail.isEmpty) return;

    await widget.appState.api.assignContactRole(
      ownerEmail: ownerEmail,
      contactEmail: contact.email,
      contactName: contact.name,
      role: role,
    );

    if (!mounted) return;
    setState(() {
      _contacts = _contacts
          .map((c) => c.email == contact.email ? c.copyWith(assignedRole: role) : c)
          .toList();
      _notice = 'Assigned "$role" to ${contact.name}. Priority Inbox updated!';
    });
    await widget.appState.refreshAll(silent: true);
    Future.delayed(const Duration(seconds: 3), () {
      if (mounted) setState(() => _notice = null);
    });
  }

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    final myEmail = (widget.appState.user?.email ?? '').toLowerCase();

    return RefreshIndicator(
      color: sand.accent,
      onRefresh: _loadContacts,
      child: ListView(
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
                      Icon(Icons.manage_accounts_rounded,
                          size: 18, color: sand.accent),
                      const SizedBox(width: 8),
                      Expanded(
                        child: Text(
                          'Assign Roles to Workspace Contacts',
                          style: TextStyle(
                            fontSize: 15,
                            fontWeight: FontWeight.w700,
                            color: sand.textPrimary,
                          ),
                        ),
                      ),
                      OutlinedButton.icon(
                        onPressed: _loadContacts,
                        icon: const Icon(Icons.refresh_rounded, size: 15),
                        label: const Text('Refresh'),
                        style: OutlinedButton.styleFrom(
                          foregroundColor: sand.textPrimary,
                          side: BorderSide(color: sand.border),
                          padding: const EdgeInsets.symmetric(
                              horizontal: 10, vertical: 6),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 6),
                  Text(
                    'Assign who each contact is to you (VIP, Professor, Family, Manager, Friend) and their messages automatically re-rank in your Priority Inbox.',
                    style: TextStyle(fontSize: 12, color: sand.textSecondary),
                  ),
                ],
              ),
            ),
          ),
          if (_notice != null) ...[
            const SizedBox(height: 10),
            Container(
              padding: const EdgeInsets.all(12),
              decoration: BoxDecoration(
                color: sand.successBg,
                borderRadius: BorderRadius.circular(12),
                border:
                    Border.all(color: sand.successText.withValues(alpha: 0.3)),
              ),
              child: Row(
                children: [
                  Icon(Icons.check_circle_rounded,
                      size: 16, color: sand.successText),
                  const SizedBox(width: 8),
                  Expanded(
                    child: Text(
                      _notice!,
                      style: TextStyle(
                        fontSize: 12,
                        fontWeight: FontWeight.w600,
                        color: sand.successText,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ],
          const SizedBox(height: 12),
          if (_loading)
            const Padding(
              padding: EdgeInsets.all(40),
              child: Center(child: CircularProgressIndicator()),
            )
          else if (_contacts.isEmpty)
            Card(
              child: Padding(
                padding: const EdgeInsets.all(24),
                child: Center(
                  child: Text(
                    'No contacts found in the system yet.',
                    style: TextStyle(fontSize: 12.5, color: sand.textSecondary),
                  ),
                ),
              ),
            )
          else
            ..._contacts.map((contact) {
              final currentRole =
                  contact.assignedRole.isEmpty ? 'Auto' : contact.assignedRole;
              final isSelf = contact.email.toLowerCase() == myEmail;
              return Padding(
                padding: const EdgeInsets.only(bottom: 10),
                child: Card(
                  child: Padding(
                    padding: const EdgeInsets.all(14),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            CircleAvatar(
                              radius: 20,
                              backgroundColor: sand.accent,
                              child: Text(
                                contact.name
                                    .substring(
                                        0, contact.name.length.clamp(0, 2))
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
                                          contact.name,
                                          style: TextStyle(
                                            fontSize: 14,
                                            fontWeight: FontWeight.w700,
                                            color: sand.textPrimary,
                                          ),
                                          overflow: TextOverflow.ellipsis,
                                        ),
                                      ),
                                      if (currentRole == 'VIP') ...[
                                        const SizedBox(width: 5),
                                        Icon(Icons.workspace_premium_rounded,
                                            size: 15,
                                            color: Colors.amber.shade600),
                                      ],
                                      if (isSelf) ...[
                                        const SizedBox(width: 6),
                                        Container(
                                          padding: const EdgeInsets.symmetric(
                                              horizontal: 6, vertical: 2),
                                          decoration: BoxDecoration(
                                            color: sand.bgSurfaceSecondary,
                                            borderRadius:
                                                BorderRadius.circular(6),
                                          ),
                                          child: Text(
                                            'You',
                                            style: TextStyle(
                                              fontSize: 10,
                                              color: sand.textSecondary,
                                            ),
                                          ),
                                        ),
                                      ],
                                    ],
                                  ),
                                  Text(
                                    contact.email,
                                    style: TextStyle(
                                      fontSize: 11.5,
                                      color: sand.textSecondary,
                                    ),
                                    overflow: TextOverflow.ellipsis,
                                  ),
                                ],
                              ),
                            ),
                            Container(
                              padding: const EdgeInsets.symmetric(
                                  horizontal: 10, vertical: 4),
                              decoration: BoxDecoration(
                                color: sand.bgSurfaceSecondary,
                                borderRadius: BorderRadius.circular(999),
                                border: Border.all(color: sand.border),
                              ),
                              child: Text(
                                currentRole,
                                style: TextStyle(
                                  fontSize: 11,
                                  fontWeight: FontWeight.w700,
                                  color: sand.textPrimary,
                                ),
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 12),
                        Wrap(
                          spacing: 6,
                          runSpacing: 6,
                          children: _assignableRoles.map((roleOpt) {
                            final active = currentRole.toLowerCase() ==
                                roleOpt.$1.toLowerCase();
                            return ChoiceChip(
                              label: Text(roleOpt.$2),
                              selected: active,
                              onSelected: (_) =>
                                  _assignRole(contact, roleOpt.$1),
                              selectedColor: sand.accent,
                              backgroundColor: sand.bgSurfaceSecondary,
                              labelStyle: TextStyle(
                                fontSize: 11,
                                fontWeight: FontWeight.w600,
                                color:
                                    active ? Colors.white : sand.textSecondary,
                              ),
                              side: BorderSide(
                                color: active ? sand.accent : sand.border,
                              ),
                              visualDensity: VisualDensity.compact,
                            );
                          }).toList(),
                        ),
                      ],
                    ),
                  ),
                ),
              );
            }),
        ],
      ),
    );
  }
}
