import 'package:flutter/material.dart';
import 'app/main_shell.dart';
import 'pages/auth/auth_page.dart';
import 'state/app_state.dart';
import 'theme/app_theme.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const IntelliDispatchApp());
}

class IntelliDispatchApp extends StatefulWidget {
  const IntelliDispatchApp({super.key});

  @override
  State<IntelliDispatchApp> createState() => _IntelliDispatchAppState();
}

class _IntelliDispatchAppState extends State<IntelliDispatchApp> {
  final AppState _appState = AppState();

  @override
  void dispose() {
    _appState.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: _appState,
      builder: (context, _) {
        return MaterialApp(
          title: 'IntelliDispatch',
          debugShowCheckedModeBanner: false,
          theme: AppTheme.light(),
          darkTheme: AppTheme.dark(),
          themeMode: _appState.themeMode,
          home: _appState.initializing
              ? const Scaffold(
                  body: Center(child: CircularProgressIndicator()),
                )
              : _appState.user == null
                  ? AuthPage(appState: _appState)
                  : MainShell(appState: _appState),
        );
      },
    );
  }
}
