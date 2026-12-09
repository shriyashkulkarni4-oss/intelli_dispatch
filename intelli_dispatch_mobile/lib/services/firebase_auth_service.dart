import 'dart:convert';
import 'package:http/http.dart' as http;
import '../models/notification_models.dart';

class FirebaseAuthService {
  // Matches the Firebase project configuration in src/lib/firebase.ts
  static const String _apiKey = 'AIzaSyAg-QmgPkrobRrGNrmtVAqI0P68Gy-xOrc';
  static const String _base = 'https://identitytoolkit.googleapis.com/v1/accounts';

  static String deriveNameFromEmail(String email) {
    final prefix = email.split('@').first;
    final cleaned = prefix
        .replaceAll(RegExp(r'[._-]+'), ' ')
        .trim();
    if (cleaned.isEmpty) return 'User';
    return cleaned
        .split(' ')
        .where((w) => w.isNotEmpty)
        .map((w) => w[0].toUpperCase() + w.substring(1))
        .join(' ');
  }

  Future<AuthUser> signIn(String email, String password) async {
    final cleanEmail = email.trim().toLowerCase();
    final res = await http.post(
      Uri.parse('$_base:signInWithPassword?key=$_apiKey'),
      headers: {'Content-Type': 'application/json'},
      body: jsonEncode({
        'email': cleanEmail,
        'password': password,
        'returnSecureToken': true,
      }),
    );
    final data = jsonDecode(res.body) as Map<String, dynamic>;
    if (res.statusCode != 200) {
      throw Exception(_mapError(data['error']?['message']?.toString() ?? ''));
    }
    final displayName = (data['displayName'] ?? '').toString().trim();
    return AuthUser(
      uid: (data['localId'] ?? '').toString(),
      name: displayName.isEmpty ? deriveNameFromEmail(cleanEmail) : displayName,
      email: cleanEmail,
    );
  }

  Future<AuthUser> signUp(String name, String email, String password) async {
    final cleanEmail = email.trim().toLowerCase();
    final cleanName = name.trim().isEmpty ? deriveNameFromEmail(cleanEmail) : name.trim();
    final res = await http.post(
      Uri.parse('$_base:signUp?key=$_apiKey'),
      headers: {'Content-Type': 'application/json'},
      body: jsonEncode({
        'email': cleanEmail,
        'password': password,
        'returnSecureToken': true,
      }),
    );
    final data = jsonDecode(res.body) as Map<String, dynamic>;
    if (res.statusCode != 200) {
      throw Exception(_mapError(data['error']?['message']?.toString() ?? ''));
    }
    final idToken = (data['idToken'] ?? '').toString();
    if (idToken.isNotEmpty) {
      await http.post(
        Uri.parse('$_base:update?key=$_apiKey'),
        headers: {'Content-Type': 'application/json'},
        body: jsonEncode({
          'idToken': idToken,
          'displayName': cleanName,
          'returnSecureToken': false,
        }),
      );
    }
    return AuthUser(
      uid: (data['localId'] ?? '').toString(),
      name: cleanName,
      email: cleanEmail,
    );
  }

  String _mapError(String code) {
    if (code.contains('EMAIL_EXISTS')) {
      return 'An account with this email already exists. Please sign in instead.';
    }
    if (code.contains('INVALID_LOGIN_CREDENTIALS') ||
        code.contains('INVALID_PASSWORD') ||
        code.contains('EMAIL_NOT_FOUND')) {
      return 'Invalid email or password. Create an account on Sign Up if you are new.';
    }
    if (code.contains('WEAK_PASSWORD')) {
      return 'Password must be at least 6 characters long.';
    }
    if (code.contains('INVALID_EMAIL')) {
      return 'Please enter a valid email address.';
    }
    if (code.contains('TOO_MANY_ATTEMPTS')) {
      return 'Too many failed attempts. Please wait a moment and try again.';
    }
    return code.isEmpty ? 'Authentication failed.' : code;
  }
}
