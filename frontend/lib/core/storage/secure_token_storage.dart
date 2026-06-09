import 'package:flutter_secure_storage/flutter_secure_storage.dart';

/// Wraps secure (keychain/keystore) storage. Used to persist JWT pairs.
class SecureTokenStorage {
  SecureTokenStorage(this._storage);

  static const _accessKey = 'stratosphere.access';
  static const _refreshKey = 'stratosphere.refresh';

  final FlutterSecureStorage _storage;

  Future<void> saveTokens({required String accessToken, required String refreshToken}) async {
    await _storage.write(key: _accessKey, value: accessToken);
    await _storage.write(key: _refreshKey, value: refreshToken);
  }

  Future<String?> readAccessToken() => _storage.read(key: _accessKey);
  Future<String?> readRefreshToken() => _storage.read(key: _refreshKey);

  Future<void> clear() async {
    await _storage.delete(key: _accessKey);
    await _storage.delete(key: _refreshKey);
  }
}
