/// Maps backend ApiResponse error envelopes to client-side exceptions.
class ApiException implements Exception {
  ApiException(this.code, this.message, [this.details]);

  final String code;
  final String message;
  final Object? details;

  @override
  String toString() => 'ApiException($code): $message';
}
