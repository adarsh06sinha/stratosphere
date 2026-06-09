# Frontend (Flutter)

Cross-platform client for Stratosphere (Web, Android, iOS).

## Stack
- Flutter 3.24+ / Dart 3.5+
- Riverpod (state)
- GoRouter (routing)
- Dio (HTTP)
- flutter_secure_storage (tokens)

## Bootstrap

```bash
flutter pub get
flutter run -d chrome \
  --dart-define=STRATOSPHERE_API_BASE_URL=http://localhost:8080/api/v1
```

## Generate platform shells

This repo intentionally ships only `lib/` to avoid committing
auto-generated platform folders. Re-generate them before building:

```bash
flutter create --platforms=web,android,ios .
flutter pub get
```

## Layout

```
lib/
├── core/           # config, network, storage, errors, utils
├── features/       # auth, dashboard, users, organizations (vertical slices)
├── routing/        # GoRouter
├── theme/          # Material 3 themes
└── shared/         # cross-feature widgets
```
