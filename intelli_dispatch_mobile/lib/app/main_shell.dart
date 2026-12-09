import 'package:flutter/material.dart';
import '../pages/analytics/analytics_page.dart';
import '../pages/benchmark/benchmark_lab_page.dart';
import '../pages/inbox/priority_inbox_page.dart';
import '../pages/queue/queue_monitor_page.dart';
import '../pages/roles/assign_role_page.dart';
import '../pages/send/send_message_page.dart';
import '../pages/settings/settings_page.dart';
import '../state/app_state.dart';
import '../theme/app_theme.dart';
import '../widgets/top_app_bar.dart';

class MainShell extends StatefulWidget {
  final AppState appState;

  const MainShell({super.key, required this.appState});

  @override
  State<MainShell> createState() => _MainShellState();
}

class _MainShellState extends State<MainShell> {
  int _tabIndex = 0;

  static const _tabMeta = [
    ('Priority Inbox', 'Ranked by urgency, deadline, sender & availability'),
    ('Send Message', 'Pick an app, choose a contact & send AI-rated messages'),
    ('Assign Role', 'Assign sender roles to boost or tune priority ranking'),
    ('DAA Engine & Queue', 'Scheduling structures & worker pool'),
    ('Analytics & Logs', 'Throughput, platform insights & Huffman logs'),
    ('Benchmark Lab', 'Run pure-Java DAA benchmarks across Units I–V'),
  ];

  void _openSettings() {
    Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder: (_) => SettingsPage(appState: widget.appState),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    final state = widget.appState;
    final meta = _tabMeta[_tabIndex];

    final pages = [
      PriorityInboxPage(
        appState: state,
        onGoToSend: () => setState(() => _tabIndex = 1),
      ),
      SendMessagePage(appState: state),
      AssignRolePage(appState: state),
      QueueMonitorPage(appState: state),
      AnalyticsPage(appState: state),
      BenchmarkLabPage(appState: state),
    ];

    return Scaffold(
      appBar: TopHeadingBar(
        appState: state,
        title: meta.$1,
        subtitle: meta.$2,
        onOpenSettings: _openSettings,
      ),
      body: IndexedStack(
        index: _tabIndex,
        children: pages,
      ),
      bottomNavigationBar: Container(
        decoration: BoxDecoration(
          border: Border(top: BorderSide(color: sand.border)),
        ),
        child: NavigationBar(
          selectedIndex: _tabIndex,
          height: 66,
          onDestinationSelected: (i) => setState(() => _tabIndex = i),
          destinations: [
            NavigationDestination(
              icon: Badge(
                isLabelVisible: state.visibleCount > 0,
                label: Text('${state.visibleCount}'),
                backgroundColor: sand.accent,
                textColor: Colors.white,
                child: const Icon(Icons.inbox_rounded),
              ),
              label: 'Inbox',
            ),
            const NavigationDestination(
              icon: Icon(Icons.send_rounded),
              label: 'Send',
            ),
            const NavigationDestination(
              icon: Icon(Icons.manage_accounts_rounded),
              label: 'Roles',
            ),
            const NavigationDestination(
              icon: Icon(Icons.layers_rounded),
              label: 'Queue',
            ),
            const NavigationDestination(
              icon: Icon(Icons.bar_chart_rounded),
              label: 'Analytics',
            ),
            const NavigationDestination(
              icon: Icon(Icons.science_rounded),
              label: 'Bench',
            ),
          ],
        ),
      ),
    );
  }
}
