# Stratosphere

> **Enterprise SaaS platform reference architecture** — Spring Boot 3 + Java 21
> backend, Flutter cross-platform client, full DevOps story from local Docker
> Compose through Kubernetes + Helm.

[![Backend CI](https://github.com/adarsh06sinha/stratosphere/actions/workflows/backend-ci.yml/badge.svg)](https://github.com/adarsh06sinha/stratosphere/actions/workflows/backend-ci.yml)
[![Frontend CI](https://github.com/adarsh06sinha/stratosphere/actions/workflows/frontend-ci.yml/badge.svg)](https://github.com/adarsh06sinha/stratosphere/actions/workflows/frontend-ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

---

## What it is

Stratosphere demonstrates how to build a production-grade SaaS backend
following Clean Architecture / DDD / Hexagonal layering, with first-class
support for:

- **Authentication & authorization** — JWT access + opaque refresh tokens, BCrypt(12), RBAC (`SUPER_ADMIN` / `ADMIN` / `MANAGER` / `USER`)
- **Tenant-aware aggregates** — `User`, `Organization` with soft-delete and full audit trail (createdBy / updatedBy / createdAt / updatedAt)
- **Observability** — Micrometer → Prometheus, structured JSON logs with correlation IDs, Actuator health/readiness/liveness probes
- **Caching** — Redis with named caches and TTL-per-cache
- **Resilience** — Resilience4j rate-limiting on auth endpoints
- **OpenAPI** — Swagger UI at `/api/v1/swagger-ui.html`
- **Data integrity** — Flyway migrations, JPA `ddl-auto: validate`
- **Multi-channel notifications** — extensible `NotificationSender` port; Email impl included, SMS / WhatsApp / Push trivial to add

## Architecture at a glance

```mermaid
flowchart LR
  subgraph Client
    F[Flutter App<br/>Web / Android / iOS]
  end

  subgraph Edge
    N[Nginx / Ingress<br/>TLS + Rate limit]
  end

  subgraph Backend["Spring Boot 3 (Java 21)"]
    A[API Layer<br/>Controllers + Filters]
    APP[Application Layer<br/>Services + DTOs + Mappers]
    D[Domain Layer<br/>Aggregates + IDs + Errors]
    I[Infrastructure Layer<br/>JPA + Cache + Notifications]
  end

  subgraph DataPlane
    PG[(PostgreSQL 16)]
    R[(Redis 7)]
    SMTP[(SES / SMTP)]
  end

  subgraph Ops
    PROM[Prometheus]
    GRAF[Grafana]
  end

  F -->|HTTPS + JWT| N --> A --> APP --> D
  APP --> I
  I --> PG
  I --> R
  I --> SMTP
  A -.metrics.-> PROM --> GRAF
```

See full deep-dive in [`docs/architecture/ARCHITECTURE.md`](docs/architecture/ARCHITECTURE.md)
and decisions in [`docs/decisions/`](docs/decisions/).

## Repository layout

```
stratosphere/
├── backend/                 # Spring Boot 3.4 + Java 21 (Maven)
│   ├── src/main/java/com/stratosphere/
│   │   ├── domain/          # Pure domain types — no Spring deps
│   │   ├── application/     # Services + DTOs + Mappers + Ports
│   │   ├── infrastructure/  # JPA, Redis, Notifications
│   │   ├── api/             # REST controllers + advice + wrappers
│   │   ├── security/        # JWT + SecurityFilterChain
│   │   └── config/          # @Configuration / @ConfigurationProperties
│   ├── src/main/resources/db/migration/  # Flyway
│   └── Dockerfile
├── frontend/                # Flutter (Web + Android + iOS)
│   └── lib/{core,features,routing,theme,shared}/
├── infra/
│   ├── docker/              # docker-compose for local dev
│   ├── kubernetes/          # Raw manifests
│   ├── helm/stratosphere/   # Helm chart
│   └── nginx/               # Reverse proxy config
├── .github/workflows/       # CI/CD
└── docs/                    # Architecture, ADRs, runbooks, API
```

## Quick start (local)

### 1. Backend (no Docker)

```bash
cd backend
# Spin up a Postgres + Redis in your preferred way, then:
SPRING_PROFILES_ACTIVE=local \
  STRATOSPHERE_DB_URL=jdbc:postgresql://localhost:5432/stratosphere \
  STRATOSPHERE_DB_USER=stratosphere \
  STRATOSPHERE_DB_PASSWORD=stratosphere \
  STRATOSPHERE_JWT_SECRET=local-dev-secret-please-replace-with-32byte-string \
  mvn spring-boot:run
```

Then visit:
- Swagger UI:    http://localhost:8080/api/v1/swagger-ui.html
- Health probes: http://localhost:8080/actuator/health
- Prometheus:    http://localhost:8080/actuator/prometheus

### 2. Backend + Postgres + Redis + Mailhog via Docker

```bash
docker compose -f infra/docker/docker-compose.yml up --build
```

Mailhog UI: http://localhost:8025 (catches all outgoing emails in dev).

### 3. Frontend

```bash
cd frontend
flutter create --platforms=web,android,ios .   # one-time
flutter pub get
flutter run -d chrome \
  --dart-define=STRATOSPHERE_API_BASE_URL=http://localhost:8080/api/v1
```

## Default credentials

A super-admin is seeded by Flyway `V2`:

| Field    | Value                       |
|----------|-----------------------------|
| Email    | `admin@stratosphere.local`  |
| Password | `ChangeMe!2026`             |
| Role     | `SUPER_ADMIN`               |

**Rotate immediately** on any non-local environment.

## API contract

Every endpoint responds with the shape:

```json
{
  "success":   true,
  "message":   "User created successfully",
  "data":      { /* response payload */ },
  "error":     null,
  "timestamp": "2026-01-01T00:00:00Z"
}
```

Full route reference: [`docs/api/API.md`](docs/api/API.md).
Interactive: `http://localhost:8080/api/v1/swagger-ui.html`.

## Testing

```bash
cd backend
mvn test                                          # unit tests
mvn -Dtest='*IntegrationTest' test                # integration (needs Docker)
mvn verify                                        # coverage report → target/site/jacoco/
```

## Deployment

- **Docker:** `docker compose -f infra/docker/docker-compose.yml up`
- **K8s (raw):** `kubectl apply -f infra/kubernetes/`
- **Helm:** `helm install stratosphere infra/helm/stratosphere`

Full guide: [`docs/deployment/PRODUCTION.md`](docs/deployment/PRODUCTION.md).

## Documentation map

- [Architecture deep-dive](docs/architecture/ARCHITECTURE.md)
- [ER diagram](docs/architecture/ER.md)
- [API reference](docs/api/API.md)
- [Local setup](docs/deployment/LOCAL.md)
- [Production deployment](docs/deployment/PRODUCTION.md)
- ADRs:
  - [0001 — Spring MVC + JPA over WebFlux](docs/decisions/0001-mvc-vs-webflux.md)
  - [0002 — Hexagonal layering](docs/decisions/0002-hexagonal-architecture.md)
  - [0003 — JWT + opaque refresh tokens](docs/decisions/0003-jwt-and-refresh-tokens.md)

## Status & roadmap

This is an **MVP reference architecture**, not a hosted product. The auth /
user / organization / audit / dashboard / notification scaffolding is real
and tested. The Flutter app ships a login screen and a dashboard stub —
the remaining CRUD screens (`users`, `organizations`) are routed but TODO.

Tracked future work:
- [ ] Reset-password token store (auth currently exposes endpoint, throws `501`)
- [ ] SMS / WhatsApp / Push notifiers (`NotificationSender` interface is ready)
- [ ] Dashboard monthly growth — replace placeholder math with time-bucketed query
- [ ] Real Sonar / Checkstyle / PMD configs (workflow stub is in place)
- [ ] Flutter user + org CRUD screens

## License

MIT
