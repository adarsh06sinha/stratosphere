import 'package:dio/dio.dart';

import '../../core/errors/api_exception.dart';
import '../../core/storage/secure_token_storage.dart';

class AuthRepository {
  AuthRepository(this._dio, this._storage);

  final Dio _dio;
  final SecureTokenStorage _storage;

  Future<void> login(String email, String password) async {
    try {
      final res = await _dio.post('/auth/login', data: {
        'email': email,
        'password': password,
      });
      final data = res.data['data'];
      await _storage.saveTokens(
        accessToken: data['accessToken'],
        refreshToken: data['refreshToken'],
      );
    } on DioException catch (e) {
      throw _toApiException(e);
    }
  }

  Future<void> logout() async {
    try {
      await _dio.post('/auth/logout');
    } catch (_) {
      // Best-effort — clear local tokens regardless.
    } finally {
      await _storage.clear();
    }
  }

  Future<String?> tryLoadSession() async {
    final token = await _storage.readAccessToken();
    if (token == null) return null;
    // Could decode the JWT to extract email; for the scaffold we return a placeholder.
    return 'restored@session';
  }

  ApiException _toApiException(DioException e) {
    final err = e.response?.data is Map ? e.response!.data['error'] : null;
    return ApiException(
      err?['code']?.toString() ?? 'NETWORK_ERROR',
      err?['message']?.toString() ?? e.message ?? 'Request failed',
    );
  }
}
