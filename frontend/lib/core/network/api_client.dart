import 'package:dio/dio.dart';
import '../config/app_config.dart';
import '../storage/secure_token_storage.dart';

/// Builds the singleton Dio client and installs:
///   - bearer token injection (if present)
///   - 401-triggered refresh-and-retry
///   - basic timeout + content-type config
class ApiClientFactory {
  ApiClientFactory(this._storage);

  final SecureTokenStorage _storage;

  Dio build() {
    final dio = Dio(BaseOptions(
      baseUrl: AppConfig.apiBaseUrl,
      connectTimeout: AppConfig.apiTimeout,
      receiveTimeout: AppConfig.apiTimeout,
      contentType: 'application/json',
    ));

    dio.interceptors.add(InterceptorsWrapper(
      onRequest: (options, handler) async {
        final token = await _storage.readAccessToken();
        if (token != null) {
          options.headers['Authorization'] = 'Bearer $token';
        }
        handler.next(options);
      },
      onError: (e, handler) async {
        // 401 — try one refresh + retry. Beyond that, propagate.
        if (e.response?.statusCode == 401) {
          final refresh = await _storage.readRefreshToken();
          if (refresh != null) {
            try {
              final res = await Dio(BaseOptions(baseUrl: AppConfig.apiBaseUrl))
                  .post('/auth/refresh', data: {'refreshToken': refresh});
              final data = res.data['data'];
              await _storage.saveTokens(
                accessToken: data['accessToken'],
                refreshToken: data['refreshToken'],
              );
              // Retry original request with new token
              e.requestOptions.headers['Authorization'] = 'Bearer ${data['accessToken']}';
              final retry = await dio.fetch(e.requestOptions);
              return handler.resolve(retry);
            } catch (_) {
              await _storage.clear();
            }
          }
        }
        handler.next(e);
      },
    ));

    return dio;
  }
}
