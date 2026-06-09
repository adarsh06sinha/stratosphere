# ADR 0002 — Hexagonal layering inside a modular monolith

## Status

Accepted — 2026-01-01.

## Context

We need a layout that:
1. Makes the domain model the center of the system, not the database.
2. Lets us swap adapters (e.g. Email → SMS, Postgres → Aurora, BCrypt → Argon2) without ripping up business logic.
3. Stays a single deployable until the team and traffic justifies splitting.
4. Allows new contributors to find where a feature lives in under a minute.

## Decision

**Hexagonal (ports & adapters) inside a modular monolith.** Four layers,
strict dependency direction inward.

```
api → application → domain
infrastructure → application.port (implements) → domain
```

Concretely:
- `domain.*` — pure Java, zero Spring/Jakarta deps. Aggregates, value objects, IDs, errors.
- `application.*` — orchestration (services), DTOs, mappers, **outbound ports** (`NotificationSender`, future `EventPublisher`, etc.).
- `api.*` — HTTP boundary (controllers, exception advice, response wrapper, correlation filter).
- `infrastructure.*` — Spring/JPA/Redis/SES adapters. Implements ports declared in `application/port`.

## Why not classic 3-layer (controller → service → repository)?

Because that pattern bleeds infrastructure into the domain (entities used
as the canonical type), and there's no inversion at the boundary — you
can't substitute an alternative `NotificationSender` without changing
business code.

## Why a modular monolith and not microservices?

This is an MVP at 0–10K MAU scale. Microservices add network latency,
distributed-tracing complexity, eventually-consistent reads, and ops
overhead that buy us nothing at this scale. Once a module is a clear
hot spot AND owns its data, we extract it. Until then, package boundaries
are enforced by code review.

## Consequences

**Positive:**
- New feature = new domain types + new service + new controller. No
  rewiring of cross-cutting infra.
- Easy to onboard: the dependency arrows always point inward; the closer
  you get to `domain`, the simpler the code.
- Test pyramid is natural — unit-test services with mocked ports, integration-test repositories against Testcontainers.

**Negative:**
- The module boundary is enforced socially (review) rather than by the
  compiler. A Gradle/Maven sub-module split or `archunit` test would be
  a future hardening step.
