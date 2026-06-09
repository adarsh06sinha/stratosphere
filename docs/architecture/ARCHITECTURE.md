# Architecture

This document is the canonical map of how Stratosphere fits together.
Read this once and you can navigate any change.

## 1. Layers

Stratosphere uses **hexagonal (ports & adapters) architecture** inside a
modular monolith. Four layers, with strict dependency direction inward:

```
┌─────────────────────────────────────────────────────────────────┐
│ API Layer        - Controllers, ExceptionAdvice, ResponseWrapper │  ◀── HTTP
│                    Knows about HTTP, JSON, Spring MVC.           │
├─────────────────────────────────────────────────────────────────┤
│ Application Layer - Services, DTOs, MapStruct mappers, Ports    │
│                    Orchestrates use cases. No HTTP, no JPA.     │
├─────────────────────────────────────────────────────────────────┤
│ Domain Layer     - Aggregates, value objects, IDs, errors       │
│                    Pure Java. No Spring. No Jakarta. No nothing.│
├─────────────────────────────────────────────────────────────────┤
│ Infrastructure   - JPA entities, Redis, SES, etc. Adapters.     │  ◀── DB / SMTP / Cache
└─────────────────────────────────────────────────────────────────┘
```

**Direction of dependencies:**
- API   → Application
- Application → Domain (always allowed)
- Infrastructure → Domain + Application Ports (implements ports)
- Domain has zero outward dependencies

The application layer publishes **ports** (in `application/port/`) that
the infrastructure layer **implements**. Example: `NotificationSender`
is a port; `EmailNotificationSender` is the adapter.

## 2. End-to-end happy path

```mermaid
sequenceDiagram
  autonumber
  participant C as Flutter Client
  participant N as Nginx / Ingress
  participant A as AuthController
  participant S as AuthService
  participant U as UserRepository
  participant J as JwtService
  participant R as RefreshTokenService
  participant DB as Postgres

  C->>N: POST /api/v1/auth/login {email, password}
  N->>A: forward
  A->>S: login(req)
  S->>U: findByEmailIgnoreCase
  U->>DB: SELECT
  DB-->>U: row
  U-->>S: UserEntity
  S->>S: passwordEncoder.matches
  S->>J: issueAccessToken(sub, role)
  S->>R: issue(userId)
  R->>DB: INSERT refresh_tokens
  S-->>A: TokenPair
  A-->>C: 200 ApiResponse{success:true, data:{access,refresh}}
```

## 3. Cross-cutting concerns

| Concern              | Implementation                                        |
|----------------------|--------------------------------------------------------|
| Correlation IDs      | `CorrelationIdFilter` → MDC → SLF4J pattern → echoed header |
| Structured logging   | `logback-spring.xml` JSON encoder (non-local profiles) |
| Auth (incoming)      | `JwtAuthenticationFilter` installs `StratospherePrincipal` |
| Auth (RBAC)          | `@PreAuthorize("hasAnyRole(...)")` on controllers      |
| Auditing of writes   | `@CreatedBy/@LastModifiedBy` via `AuditorAware`        |
| Auditing of actions  | `AuditService.record(...)` writes to `audit_log`       |
| Validation           | `jakarta.validation` on DTOs + `@Valid` on controllers |
| Errors               | `GlobalExceptionHandler` → uniform `ApiResponse.error`  |
| Caching              | Spring Cache + Redis, named per-cache TTLs in `CacheConfig` |
| Rate limiting        | Resilience4j `@RateLimiter` on `/auth/login` & `/auth/forgot-password` |
| Metrics              | Micrometer → `/actuator/prometheus`                    |
| Health probes        | `/actuator/health/{liveness,readiness}` (K8s probes)   |

## 4. Module map

```
com.stratosphere
├── StratosphereApplication            (bootstrap, @EnableJpaAuditing, @EnableCaching, @EnableAsync)
├── domain.*                           (pure domain: User, Organization, Role, Status, IDs, exceptions)
├── application.*                      (services, DTOs, mappers, ports)
├── api.*                              (controllers, exception advice, response wrappers, correlation filter)
├── security.*                         (JwtService, JwtAuthenticationFilter, SecurityConfig, principal, util)
├── infrastructure.persistence.entity  (JPA entities - auditable)
├── infrastructure.persistence.repository (Spring Data JPA repositories)
├── infrastructure.notification        (EmailNotificationSender, LoggingEmailNotificationSender)
└── config.*                           (CacheConfig, OpenApiConfig, JpaAuditingConfig, SecurityProperties)
```

## 5. Database

Postgres 16. Each migration is `V<n>__<description>.sql` under
`backend/src/main/resources/db/migration/`. Hibernate is set to
`ddl-auto: validate` - **Flyway owns the schema**, JPA validates it
matches at boot.

Indexes are intentional, not casual:
- `users.email` - unique, lower-cased (functional index)
- `users.status`, `users.organization_id`, `users.role` - search filters
- `organizations.organization_name` - unique, lower-cased
- `audit_log (user_id, occurred_at DESC)` - time-range queries per user

## 6. Why this shape

See the ADRs:
- [0001 - Spring MVC + JPA over WebFlux](../decisions/0001-mvc-vs-webflux.md)
- [0002 - Hexagonal layering](../decisions/0002-hexagonal-architecture.md)
- [0003 - JWT + opaque refresh tokens](../decisions/0003-jwt-and-refresh-tokens.md)
