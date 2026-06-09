# Local Development

## Prerequisites

- **JDK 21** (`brew install --cask temurin@21` on macOS)
- **Maven 3.9+** (`brew install maven`)
- **Docker Desktop** or equivalent (for Postgres, Redis, Mailhog)
- **Flutter 3.24+** (only if you want to run the client)

## Path A - Everything in Docker Compose

The fastest way to see the platform running end-to-end:

```bash
docker compose -f infra/docker/docker-compose.yml up --build
```

This brings up:
- Postgres 16 on `localhost:5432`
- Redis 7 on `localhost:6379`
- Mailhog on `localhost:1025` (SMTP) + `localhost:8025` (Web UI)
- Backend on `localhost:8080`

Tear down with:

```bash
docker compose -f infra/docker/docker-compose.yml down -v
```

## Path B - Backend on host, infra in Docker

```bash
# Just dependencies
docker compose -f infra/docker/docker-compose.yml up -d postgres redis mailhog

# Backend on host
cd backend
SPRING_PROFILES_ACTIVE=local \
  STRATOSPHERE_JWT_SECRET=local-dev-secret-please-replace-32byte-minimum \
  mvn spring-boot:run
```

## Path C - Pure host (no Docker)

You provide your own Postgres + Redis, then:

```bash
export STRATOSPHERE_DB_URL=jdbc:postgresql://localhost:5432/stratosphere
export STRATOSPHERE_DB_USER=stratosphere
export STRATOSPHERE_DB_PASSWORD=stratosphere
export STRATOSPHERE_REDIS_HOST=localhost
export STRATOSPHERE_REDIS_PORT=6379
export STRATOSPHERE_JWT_SECRET="local-dev-secret-please-replace-with-32-byte-minimum-string"
cd backend && mvn spring-boot:run
```

## Try it out

```bash
# Login as the seeded super-admin
curl -s http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@stratosphere.local","password":"ChangeMe!2026"}' | jq

# Use the access token
ACCESS=$(... extract from above ...)

# List users
curl -s http://localhost:8080/api/v1/users \
  -H "Authorization: Bearer $ACCESS" | jq
```

## Frontend

```bash
cd frontend
flutter create --platforms=web,android,ios .   # one-time
flutter pub get
flutter run -d chrome \
  --dart-define=STRATOSPHERE_API_BASE_URL=http://localhost:8080/api/v1
```

## Tests

```bash
cd backend
mvn test                        # all tests (Testcontainers integration needs Docker)
mvn -Dtest='JwtServiceTest' test    # one test class
mvn verify                      # builds + tests + JaCoCo report (target/site/jacoco)
```

## Troubleshooting

| Symptom                                            | Fix                                                                  |
|----------------------------------------------------|----------------------------------------------------------------------|
| `JWT secret must be at least 32 bytes`             | Export a longer `STRATOSPHERE_JWT_SECRET`                            |
| Boot fails: `relation "users" does not exist`      | Flyway didn't run - check `spring.flyway.enabled=true`               |
| Boot fails: `ddl-auto validate` mismatch           | A `@Column` is misaligned with the SQL migration - fix the migration |
| `401 Unauthorized` on a protected endpoint         | Token expired or missing - log back in or refresh                    |
| Integration tests fail with `Could not find Docker`| Start Docker Desktop. The test uses Testcontainers.                  |
