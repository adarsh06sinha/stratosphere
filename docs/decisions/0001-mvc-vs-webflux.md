# ADR 0001 — Spring MVC + JPA instead of Spring WebFlux + R2DBC

## Status

Accepted — 2026-01-01.

## Context

The initial spec asked for both `Spring WebFlux` and `Spring Data JPA`.
These two technologies serve opposite ends of the concurrency spectrum:

- **WebFlux** is non-blocking, reactive, built on Project Reactor.
- **JPA / Hibernate** is fundamentally blocking — it ties a transaction to a thread.

Putting JPA inside a WebFlux handler will block the small Reactor event-loop
pool and erase WebFlux's advantage. The only "real" reactive Spring data
access is **R2DBC**, which lacks the rich ORM (lazy associations, JPQL,
auditing entity listeners) that this codebase relies on.

## Decision

Use **Spring MVC (Tomcat) + Spring Data JPA**. This is what 90%+ of
enterprise Java backends ship in 2026.

We get:
- A mature, well-understood request/response model
- First-class `@EntityListeners(AuditingEntityListener.class)` support
- All the JPA features (typed repositories, JPQL, criteria API, `JpaSpecificationExecutor`)
- Spring Security MVC integration (no `ReactiveSecurityFilterChain` complications)
- Trivial Testcontainers integration tests

If we ever need genuine non-blocking I/O for a specific high-fan-out
endpoint (e.g. a server-sent events stream), Spring 6 supports mixing
WebFlux endpoints inside an MVC app via the WebClient — without making
the whole app reactive.

## Consequences

**Positive:**
- Less cognitive load for new contributors.
- Tooling parity (debuggers, profilers, APMs all assume blocking models work).
- Easy migration path to virtual threads (Spring Boot 3.2+) which already
  gives most of the throughput WebFlux promised, without rewriting code.

**Negative:**
- Slightly higher memory per concurrent request (Tomcat thread vs. event loop).
  Mitigated by enabling virtual threads (`spring.threads.virtual.enabled=true`)
  in a follow-up patch.

## Alternatives considered

1. **WebFlux + JPA on a bounded elastic scheduler.** Real workaround
   used in the wild, but it gives the worst of both worlds — reactive
   complexity, blocking semantics.
2. **WebFlux + R2DBC.** Genuinely reactive, but loses MapStruct ergonomics,
   loses `@EntityListeners` audit, and requires hand-rolling much of what
   JPA provides for free.
