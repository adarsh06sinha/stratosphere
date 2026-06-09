/// Configurable values for the Flutter client. Override at build time with
/// `--dart-define=STRATOSPHERE_API_BASE_URL=https://api.example.com`.
class AppConfig {
  static const String apiBaseUrl = String.fromEnvironment(
    'STRATOSPHERE_API_BASE_URL',
    defaultValue: 'http://localhost:8080/api/v1',
  );

  static const Duration apiTimeout = Duration(seconds: 30);

  static const String appName = 'Stratosphere';
}
