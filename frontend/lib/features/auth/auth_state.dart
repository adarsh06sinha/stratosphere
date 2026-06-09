/// Lightweight state object for the auth feature.
/// Using a sealed class instead of Freezed to keep the scaffold zero-codegen.
sealed class AuthState {
  const AuthState();
  const factory AuthState.unknown() = AuthUnknown;
  const factory AuthState.loading() = AuthLoading;
  const factory AuthState.unauthenticated() = AuthUnauthenticated;
  const factory AuthState.authenticated({required String email}) = AuthAuthenticated;
  const factory AuthState.error({required String message}) = AuthError;
}

final class AuthUnknown extends AuthState { const AuthUnknown(); }
final class AuthLoading extends AuthState { const AuthLoading(); }
final class AuthUnauthenticated extends AuthState { const AuthUnauthenticated(); }
final class AuthAuthenticated extends AuthState {
  const AuthAuthenticated({required this.email});
  final String email;
}
final class AuthError extends AuthState {
  const AuthError({required this.message});
  final String message;
}
