import 'dart:async';
import 'dart:convert';
import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';
import '../models/notification_models.dart';
import '../services/api_service.dart';
import '../services/firebase_auth_service.dart';

class AppState extends ChangeNotifier {
  static const String _authKey = 'intellidispatch_auth_user_v4';
  static const String _themeKey = 'intellidispatch_theme_mode';
  static const String _baseUrlKey = 'intellidispatch_api_base_url';

  final FirebaseAuthService _authService = FirebaseAuthService();
  late final ApiService api;

  ThemeMode themeMode = ThemeMode.light;
  AuthUser? user;
  bool initializing = true;
  bool loading = false;
  String? error;
  bool liveConnected = false;

  String lens = 'smart';
  String platformFilter = 'all';

  AvailabilityState? availability;
  List<RankedNotification> notifications = [];
  DaaInsightsReport? daaInsights;
  QueueStatusResponse? queueStatus;
  DeliveryConfig? deliveryConfig;
  MetricsSnapshot? metrics;
  SystemIntegrationsStatus? integrations;
  final List<LiveEventLog> liveLogs = [];

  Timer? _pollTimer;

  AppState() {
    api = ApiService(baseUrl: _defaultBaseUrl());
    _init();
  }

  static String _defaultBaseUrl() {
    if (kIsWeb) return 'http://localhost:8080';
    switch (defaultTargetPlatform) {
      case TargetPlatform.android:
        return 'http://10.0.2.2:8080';
      default:
        return 'http://localhost:8080';
    }
  }

  String get baseUrl => api.baseUrl;

  int get visibleCount =>
      notifications.where((n) => !n.breakdown.deferredByAvailability).length;

  int get heldCount =>
      notifications.where((n) => n.breakdown.deferredByAvailability).length;

  Future<void> _init() async {
    try {
      final prefs = await SharedPreferences.getInstance();
      final savedTheme = prefs.getString(_themeKey);
      if (savedTheme == 'dark') themeMode = ThemeMode.dark;

      final savedUrl = prefs.getString(_baseUrlKey);
      if (savedUrl != null && savedUrl.trim().isNotEmpty) {
        api.baseUrl = savedUrl.trim();
      }

      final rawUser = prefs.getString(_authKey);
      if (rawUser != null && rawUser.isNotEmpty) {
        user = AuthUser.fromJson(jsonDecode(rawUser) as Map<String, dynamic>);
      }
    } catch (_) {}

    initializing = false;
    notifyListeners();

    if (user != null) {
      unawaited(api.registerWorkspaceUser(user!.name, user!.email).catchError((_) {}));
      await refreshAll();
      _startPolling();
    }
  }

  Future<void> setBaseUrl(String nextUrl) async {
    final clean = nextUrl.trim();
    if (clean.isEmpty) return;
    api.baseUrl = clean;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_baseUrlKey, clean);
    notifyListeners();
    if (user != null) {
      await refreshAll();
    }
  }

  Future<void> toggleTheme() async {
    themeMode = themeMode == ThemeMode.light ? ThemeMode.dark : ThemeMode.light;
    notifyListeners();
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_themeKey, themeMode == ThemeMode.dark ? 'dark' : 'light');
  }

  Future<void> login(String email, String password) async {
    final authed = await _authService.signIn(email, password);
    await _persistUser(authed);
    unawaited(api.registerWorkspaceUser(authed.name, authed.email).catchError((_) {}));
    await refreshAll();
    _startPolling();
  }

  Future<void> signup(String name, String email, String password) async {
    final authed = await _authService.signUp(name, email, password);
    await _persistUser(authed);
    unawaited(api.registerWorkspaceUser(authed.name, authed.email).catchError((_) {}));
    await refreshAll();
    _startPolling();
  }

  Future<void> logout() async {
    _pollTimer?.cancel();
    _pollTimer = null;
    await _persistUser(null);
    notifications = [];
    liveConnected = false;
    notifyListeners();
  }

  Future<void> _persistUser(AuthUser? next) async {
    user = next;
    notifyListeners();
    final prefs = await SharedPreferences.getInstance();
    if (next == null) {
      await prefs.remove(_authKey);
    } else {
      await prefs.setString(_authKey, jsonEncode(next.toJson()));
    }
  }

  void _startPolling() {
    _pollTimer?.cancel();
    _pollTimer = Timer.periodic(const Duration(seconds: 6), (_) {
      if (user != null) {
        refreshAll(silent: true);
      }
    });
  }

  void addLog(String message) {
    final now = DateTime.now();
    final ts =
        '${now.hour.toString().padLeft(2, '0')}:${now.minute.toString().padLeft(2, '0')}:${now.second.toString().padLeft(2, '0')}';
    liveLogs.insert(
      0,
      LiveEventLog(
        id: '${now.microsecondsSinceEpoch}',
        timestamp: ts,
        message: message,
      ),
    );
    if (liveLogs.length > 40) {
      liveLogs.removeRange(40, liveLogs.length);
    }
  }

  Future<void> refreshAll({bool silent = false}) async {
    if (user == null) return;
    if (!silent) {
      loading = true;
      error = null;
      notifyListeners();
    }
    try {
      final results = await Future.wait([
        api.getAvailability(),
        api.getRankedNotifications(
          lens: lens,
          platform: platformFilter,
          recipient: user?.name,
          owner: user?.email,
        ),
        api.getDaaInsights(
          platform: platformFilter,
          recipient: user?.name,
          owner: user?.email,
        ),
        api.getQueueStatus(),
        api.getDeliveryConfig(),
        api.getMetrics(),
        api.getSystemIntegrations(),
      ]);

      availability = results[0] as AvailabilityState;
      notifications = results[1] as List<RankedNotification>;
      daaInsights = results[2] as DaaInsightsReport;
      queueStatus = results[3] as QueueStatusResponse;
      deliveryConfig = results[4] as DeliveryConfig;
      metrics = results[5] as MetricsSnapshot;
      integrations = results[6] as SystemIntegrationsStatus;
      liveConnected = true;
      error = null;
    } catch (e) {
      liveConnected = false;
      if (!silent) {
        error = e.toString().replaceFirst('Exception: ', '');
      }
    } finally {
      loading = false;
      notifyListeners();
    }
  }

  Future<void> setLens(String nextLens) async {
    lens = nextLens;
    notifyListeners();
    await refreshAll();
  }

  Future<void> setPlatformFilter(String nextPlatform) async {
    platformFilter = nextPlatform;
    notifyListeners();
    await refreshAll();
  }

  Future<void> updateAvailability(Map<String, dynamic> payload) async {
    availability = await api.updateAvailability(payload);
    addLog('Availability updated: ${availability?.mode}');
    notifyListeners();
    await refreshAll(silent: true);
  }

  Future<void> clearAllNotifications() async {
    await api.clearNotifications();
    addLog('Cleared all notifications');
    await refreshAll();
  }

  Future<void> switchStrategy(String strategy) async {
    queueStatus = await api.switchQueueStrategy(strategy);
    addLog('Switched queue strategy to $strategy');
    notifyListeners();
    await refreshAll(silent: true);
  }

  Future<void> dispatchAll() async {
    final res = await api.dispatchQueue(autoEnqueue: true, all: true);
    addLog(
      'Dispatched ${res['dispatched'] ?? 0} notifications (${res['sent'] ?? 0} sent)',
    );
    await refreshAll();
  }

  @override
  void dispose() {
    _pollTimer?.cancel();
    super.dispose();
  }
}
