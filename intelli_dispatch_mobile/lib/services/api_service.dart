import 'dart:convert';
import 'package:http/http.dart' as http;
import '../models/notification_models.dart';

class ApiService {
  String baseUrl;

  ApiService({required this.baseUrl});

  Uri _uri(String path, [Map<String, String>? query]) {
    final cleanBase = baseUrl.endsWith('/')
        ? baseUrl.substring(0, baseUrl.length - 1)
        : baseUrl;
    final parsed = Uri.parse('$cleanBase$path');
    if (query == null || query.isEmpty) return parsed;
    return parsed.replace(queryParameters: query);
  }

  Future<dynamic> _request(
    String method,
    String path, {
    Map<String, String>? query,
    Object? body,
  }) async {
    final uri = _uri(path, query);
    final headers = <String, String>{'Content-Type': 'application/json'};
    late http.Response res;
    switch (method) {
      case 'GET':
        res = await http.get(uri, headers: headers).timeout(const Duration(seconds: 45));
        break;
      case 'POST':
        res = await http
            .post(uri, headers: headers, body: body != null ? jsonEncode(body) : null)
            .timeout(const Duration(seconds: 45));
        break;
      case 'DELETE':
        res = await http.delete(uri, headers: headers).timeout(const Duration(seconds: 45));
        break;
      default:
        throw Exception('Unsupported HTTP method $method');
    }

    if (res.statusCode < 200 || res.statusCode >= 300) {
      String msg = 'Request failed (${res.statusCode})';
      try {
        final decoded = jsonDecode(res.body);
        if (decoded is Map) {
          if (decoded['error'] != null) msg = decoded['error'].toString();
          else if (decoded['message'] != null) msg = decoded['message'].toString();
        }
      } catch (_) {}
      throw Exception(msg);
    }

    if (res.body.isEmpty) return null;
    return jsonDecode(res.body);
  }

  Future<AvailabilityState> getAvailability({String? owner}) async {
    final query = (owner != null && owner.isNotEmpty) ? {'owner': owner} : null;
    final data = await _request('GET', '/api/availability', query: query);
    return AvailabilityState.fromJson(data as Map<String, dynamic>);
  }

  Future<AvailabilityState> updateAvailability(
      Map<String, dynamic> payload, {String? owner}) async {
    final query = (owner != null && owner.isNotEmpty) ? {'owner': owner} : null;
    final data =
        await _request('POST', '/api/availability', query: query, body: payload);
    return AvailabilityState.fromJson(data as Map<String, dynamic>);
  }

  Future<List<RankedNotification>> getRankedNotifications({
    String lens = 'smart',
    String platform = 'all',
    String? recipient,
    String? owner,
  }) async {
    final query = <String, String>{'lens': lens, 'platform': platform};
    if (recipient != null && recipient.isNotEmpty) query['recipient'] = recipient;
    if (owner != null && owner.isNotEmpty) query['owner'] = owner;
    final data = await _request('GET', '/api/notifications/ranked', query: query);
    return (data as List)
        .map((e) => RankedNotification.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<DaaInsightsReport> getDaaInsights({
    String platform = 'all',
    int budgetMs = 150,
    int k = 3,
    String? recipient,
    String? owner,
  }) async {
    final query = <String, String>{
      'platform': platform,
      'budgetMs': '$budgetMs',
      'k': '$k',
    };
    if (recipient != null && recipient.isNotEmpty) query['recipient'] = recipient;
    if (owner != null && owner.isNotEmpty) query['owner'] = owner;
    final data = await _request('GET', '/api/notifications/daa-insights', query: query);
    return DaaInsightsReport.fromJson(data as Map<String, dynamic>);
  }

  Future<void> submitNotification(Map<String, dynamic> payload) async {
    await _request(
      'POST',
      '/api/notifications',
      query: const {'autoProcess': 'true'},
      body: payload,
    );
  }

  Future<void> clearNotifications({String? recipient}) async {
    final query = (recipient != null && recipient.isNotEmpty)
        ? {'recipient': recipient}
        : null;
    await _request('DELETE', '/api/notifications', query: query);
  }

  Future<void> registerWorkspaceUser(String name, String email) async {
    await _request('POST', '/api/users/register', body: {'name': name, 'email': email});
  }

  Future<List<WorkspaceUserView>> searchWorkspaceUsers(String query) async {
    final data = await _request('GET', '/api/users/search', query: {'q': query});
    return (data as List)
        .map((e) => WorkspaceUserView.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<List<WorkspaceUserView>> getContactsWithRoles(String ownerEmail) async {
    final data = await _request('GET', '/api/contacts', query: {'owner': ownerEmail});
    return (data as List)
        .map((e) => WorkspaceUserView.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<void> assignContactRole({
    required String ownerEmail,
    required String contactEmail,
    required String contactName,
    required String role,
  }) async {
    await _request('POST', '/api/contacts/role', body: {
      'ownerEmail': ownerEmail,
      'contactEmail': contactEmail,
      'contactName': contactName,
      'role': role,
    });
  }

  Future<SystemIntegrationsStatus> getSystemIntegrations() async {
    final data = await _request('GET', '/api/system/integrations');
    return SystemIntegrationsStatus.fromJson(data as Map<String, dynamic>);
  }

  Future<SystemIntegrationsStatus> updateSystemIntegrations(
      Map<String, dynamic> payload) async {
    final data = await _request('POST', '/api/system/integrations', body: payload);
    return SystemIntegrationsStatus.fromJson(data as Map<String, dynamic>);
  }

  Future<QueueStatusResponse> getQueueStatus() async {
    final data = await _request('GET', '/api/queue/status');
    return QueueStatusResponse.fromJson(data as Map<String, dynamic>);
  }

  Future<void> enqueuePrioritized() async {
    await _request('POST', '/api/queue/enqueue');
  }

  Future<void> simulateAll({int count = 3}) async {
    await _request('POST', '/api/simulate/all', query: {'count': '$count'});
  }

  Future<QueueStatusResponse> switchQueueStrategy(String strategy) async {
    final data = await _request(
      'POST',
      '/api/queue/strategy/${Uri.encodeComponent(strategy)}',
    );
    return QueueStatusResponse.fromJson(data as Map<String, dynamic>);
  }

  Future<Map<String, dynamic>> dispatchQueue({
    bool autoEnqueue = true,
    bool all = true,
  }) async {
    final data = await _request(
      'POST',
      '/api/delivery/dispatch',
      query: {'autoEnqueue': '$autoEnqueue', 'all': '$all'},
    );
    return data as Map<String, dynamic>;
  }

  Future<DeliveryConfig> getDeliveryConfig() async {
    final data = await _request('GET', '/api/delivery/config');
    return DeliveryConfig.fromJson(data as Map<String, dynamic>);
  }

  Future<DeliveryConfig> updateDeliveryConfig(Map<String, dynamic> payload) async {
    final data = await _request('POST', '/api/delivery/config', body: payload);
    return DeliveryConfig.fromJson(data as Map<String, dynamic>);
  }

  Future<MetricsSnapshot> getMetrics() async {
    final data = await _request('GET', '/api/metrics');
    return MetricsSnapshot.fromJson(data as Map<String, dynamic>);
  }

  Future<List<ProcessingLogEntry>> getLogs() async {
    final data = await _request('GET', '/api/logs');
    return (data as List)
        .map((e) => ProcessingLogEntry.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<LogCompressionReport> compressLogs() async {
    final data = await _request('POST', '/api/logs/compress');
    return LogCompressionReport.fromJson(data as Map<String, dynamic>);
  }

  Future<BenchmarkResponse> runBenchmark(Map<String, dynamic> payload) async {
    final data = await _request('POST', '/api/benchmark', body: payload);
    return BenchmarkResponse.fromJson(data as Map<String, dynamic>);
  }
}
