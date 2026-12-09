import 'package:flutter/material.dart';
import '../../state/app_state.dart';
import '../../theme/app_theme.dart';

class AuthPage extends StatefulWidget {
  final AppState appState;

  const AuthPage({super.key, required this.appState});

  @override
  State<AuthPage> createState() => _AuthPageState();
}

class _AuthPageState extends State<AuthPage> {
  bool _isSignup = false;
  bool _submitting = false;
  bool _showServerConfig = false;
  String? _error;

  final _nameCtrl = TextEditingController();
  final _emailCtrl = TextEditingController();
  final _passwordCtrl = TextEditingController();
  late final TextEditingController _urlCtrl;

  @override
  void initState() {
    super.initState();
    _urlCtrl = TextEditingController(text: widget.appState.baseUrl);
  }

  @override
  void dispose() {
    _nameCtrl.dispose();
    _emailCtrl.dispose();
    _passwordCtrl.dispose();
    _urlCtrl.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    final email = _emailCtrl.text.trim();
    final password = _passwordCtrl.text;
    if (email.isEmpty || password.isEmpty) {
      setState(() => _error = 'Please enter email and password.');
      return;
    }
    setState(() {
      _submitting = true;
      _error = null;
    });
    try {
      if (_urlCtrl.text.trim().isNotEmpty &&
          _urlCtrl.text.trim() != widget.appState.baseUrl) {
        await widget.appState.setBaseUrl(_urlCtrl.text.trim());
      }
      if (_isSignup) {
        await widget.appState.signup(_nameCtrl.text.trim(), email, password);
      } else {
        await widget.appState.login(email, password);
      }
    } catch (e) {
      if (mounted) {
        setState(() {
          _error = e.toString().replaceFirst('Exception: ', '');
        });
      }
    } finally {
      if (mounted) setState(() => _submitting = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final sand = context.sand;
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(20),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 420),
              child: Card(
                child: Padding(
                  padding: const EdgeInsets.all(22),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      Row(
                        children: [
                          Container(
                            width: 40,
                            height: 40,
                            decoration: BoxDecoration(
                              gradient: const LinearGradient(
                                colors: [Color(0xFFB5895D), Color(0xFF87623E)],
                              ),
                              borderRadius: BorderRadius.circular(10),
                            ),
                            alignment: Alignment.center,
                            child: const Text(
                              'ID',
                              style: TextStyle(
                                color: Colors.white,
                                fontWeight: FontWeight.w800,
                                fontSize: 15,
                              ),
                            ),
                          ),
                          const SizedBox(width: 12),
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  'IntelliDispatch',
                                  style: TextStyle(
                                    fontSize: 18,
                                    fontWeight: FontWeight.w800,
                                    color: sand.textPrimary,
                                  ),
                                ),
                                Text(
                                  'Priority Workspace',
                                  style: TextStyle(
                                    fontSize: 11.5,
                                    color: sand.textSecondary,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          IconButton(
                            onPressed: widget.appState.toggleTheme,
                            icon: Icon(
                              widget.appState.themeMode == ThemeMode.dark
                                  ? Icons.wb_sunny_rounded
                                  : Icons.nightlight_round,
                              color: sand.textSecondary,
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 20),
                      Text(
                        _isSignup ? 'Create Workspace Account' : 'Sign In to Inbox',
                        style: TextStyle(
                          fontSize: 16,
                          fontWeight: FontWeight.w700,
                          color: sand.textPrimary,
                        ),
                      ),
                      const SizedBox(height: 4),
                      Text(
                        'Authenticated via Firebase Auth and synced with your Spring Boot dispatcher.',
                        style: TextStyle(fontSize: 12, color: sand.textSecondary),
                      ),
                      const SizedBox(height: 16),
                      if (_error != null) ...[
                        Container(
                          padding: const EdgeInsets.all(10),
                          decoration: BoxDecoration(
                            color: sand.failedBg,
                            borderRadius: BorderRadius.circular(10),
                            border: Border.all(
                                color: sand.failedText.withValues(alpha: 0.3)),
                          ),
                          child: Text(
                            _error!,
                            style: TextStyle(
                              fontSize: 12,
                              color: sand.failedText,
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                        ),
                        const SizedBox(height: 12),
                      ],
                      if (_isSignup) ...[
                        TextField(
                          controller: _nameCtrl,
                          decoration: const InputDecoration(
                            labelText: 'Full Name',
                            hintText: 'e.g. Shriyash',
                          ),
                        ),
                        const SizedBox(height: 12),
                      ],
                      TextField(
                        controller: _emailCtrl,
                        keyboardType: TextInputType.emailAddress,
                        decoration: const InputDecoration(
                          labelText: 'Email Address',
                          hintText: 'you@example.com',
                        ),
                      ),
                      const SizedBox(height: 12),
                      TextField(
                        controller: _passwordCtrl,
                        obscureText: true,
                        onSubmitted: (_) => _submit(),
                        decoration: const InputDecoration(
                          labelText: 'Password',
                          hintText: 'Minimum 6 characters',
                        ),
                      ),
                      const SizedBox(height: 10),
                      InkWell(
                        onTap: () => setState(
                            () => _showServerConfig = !_showServerConfig),
                        child: Padding(
                          padding: const EdgeInsets.symmetric(vertical: 4),
                          child: Row(
                            children: [
                              Icon(Icons.dns_rounded,
                                  size: 14, color: sand.accent),
                              const SizedBox(width: 6),
                              Text(
                                'Backend URL: ${widget.appState.baseUrl}',
                                style: TextStyle(
                                  fontSize: 11.5,
                                  color: sand.textSecondary,
                                ),
                              ),
                              const Spacer(),
                              Icon(
                                _showServerConfig
                                    ? Icons.expand_less
                                    : Icons.expand_more,
                                size: 16,
                                color: sand.textSecondary,
                              ),
                            ],
                          ),
                        ),
                      ),
                      if (_showServerConfig) ...[
                        const SizedBox(height: 6),
                        TextField(
                          controller: _urlCtrl,
                          decoration: const InputDecoration(
                            labelText: 'Spring Boot Server URL',
                            hintText: 'http://10.0.2.2:8080 or http://192.168.x.x:8080',
                          ),
                        ),
                      ],
                      const SizedBox(height: 16),
                      FilledButton(
                        onPressed: _submitting ? null : _submit,
                        style: FilledButton.styleFrom(
                          backgroundColor: sand.accent,
                          foregroundColor: Colors.white,
                          padding: const EdgeInsets.symmetric(vertical: 13),
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(10),
                          ),
                        ),
                        child: _submitting
                            ? const SizedBox(
                                width: 18,
                                height: 18,
                                child: CircularProgressIndicator(
                                  strokeWidth: 2,
                                  color: Colors.white,
                                ),
                              )
                            : Text(
                                _isSignup ? 'Create Account' : 'Sign In',
                                style: const TextStyle(
                                    fontWeight: FontWeight.w700),
                              ),
                      ),
                      const SizedBox(height: 12),
                      TextButton(
                        onPressed: () {
                          setState(() {
                            _isSignup = !_isSignup;
                            _error = null;
                          });
                        },
                        child: Text(
                          _isSignup
                              ? 'Already have an account? Sign In'
                              : "Don't have an account? Sign Up",
                          style: TextStyle(
                            fontSize: 12.5,
                            fontWeight: FontWeight.w600,
                            color: sand.accent,
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
