# ADR 0003 — JWT access tokens + opaque refresh tokens

## Status

Accepted — 2026-01-01.

## Context

Auth needs to support:
- Stateless API requests (no session lookup on every call)
- Short-lived credentials (so a leaked token has limited blast radius)
- Server-side revocation (so we can kick out a session if compromised)
- Refresh without re-prompting for password

These goals pull in different directions:
- Pure-JWT for both access and refresh: stateless but unrevokable.
- Server-side sessions for both: revokable but adds a DB hit per request.

## Decision

Hybrid scheme — well-known industry pattern:

- **Access token** is a JWT (HS256, 15 min TTL). Carries `sub` (userId),
  `email`, `role`, `orgId`. Verified per-request by `JwtAuthenticationFilter`.
  No DB lookup on the hot path.
- **Refresh token** is an opaque high-entropy random string (48 bytes of
  `SecureRandom`, URL-safe Base64). Never stored raw — only the SHA-256 hash
  is persisted in `refresh_tokens.token_hash`. Single-use (rotated on every
  refresh). 7-day TTL.

When the client refreshes:
1. Server looks up the row by hash.
2. Validates not revoked, not expired.
3. Marks the row revoked (single-use).
4. Issues a fresh access + new refresh token row.

Logout = `UPDATE refresh_tokens SET revoked = true WHERE user_id = ?`.

## Consequences

**Positive:**
- Hot path is one HMAC verify + one MDC put. No DB hit.
- A DB dump does not yield usable refresh tokens (hashes only).
- Revoking a user is a single SQL statement; their JWTs expire naturally
  within 15 minutes and they cannot refresh.
- Password change cascades to revoking all refresh tokens automatically.

**Negative:**
- A stolen *access* token works for up to 15 minutes. We accept this in
  exchange for the throughput win. Mitigations: HSTS, refuse to mint
  tokens for `INACTIVE`/`DELETED` users, log + alert on >N refreshes per
  minute per user.

## Implementation notes

- JWT signing secret must be ≥ 32 bytes; `JwtService` fails fast at boot otherwise.
- Constant-time comparisons not required — JWT verification is HMAC-SHA256 with constant-time semantics internally.
- Future: support EdDSA-based asymmetric signing if the platform fans out to multiple verifiers.
