# API Reference

All endpoints are under the base path `/api/v1`. Interactive docs are
served at `/api/v1/swagger-ui.html`.

## Response envelope

Every successful or failed response follows the same shape:

```json
{
  "success":   true,
  "message":   "User created successfully",
  "data":      { /* endpoint-specific payload */ },
  "error":     null,
  "timestamp": "2026-01-01T00:00:00Z"
}
```

On error:

```json
{
  "success": false,
  "message": "Email or password is incorrect",
  "data":    null,
  "error":   { "code": "INVALID_CREDENTIALS", "message": "...", "details": null },
  "timestamp": "2026-01-01T00:00:00Z"
}
```

## Authentication

| Method | Path                          | Auth        | Description                            |
|--------|-------------------------------|-------------|----------------------------------------|
| POST   | `/auth/register`              | public      | Create a user account                  |
| POST   | `/auth/login`                 | public      | Exchange credentials → token pair      |
| POST   | `/auth/refresh`               | public      | Rotate refresh token for a new pair    |
| POST   | `/auth/logout`                | bearer      | Revoke all refresh tokens for user     |
| POST   | `/auth/change-password`       | bearer      | Change current password                |
| POST   | `/auth/forgot-password`       | public      | Send reset email (silent on miss)      |
| POST   | `/auth/reset-password`        | public      | Complete reset (501 in MVP)            |

## Users

| Method | Path                          | Roles                    |
|--------|-------------------------------|--------------------------|
| POST   | `/users`                      | ADMIN, SUPER_ADMIN       |
| GET    | `/users/{id}`                 | any authenticated        |
| GET    | `/users?q=&status=&role=`     | any authenticated        |
| PUT    | `/users/{id}`                 | MANAGER, ADMIN, SUPER    |
| DELETE | `/users/{id}`                 | ADMIN, SUPER_ADMIN       |
| PATCH  | `/users/{id}/status?status=`  | ADMIN, SUPER_ADMIN       |

## Organizations

| Method | Path                                 | Roles                  |
|--------|--------------------------------------|------------------------|
| POST   | `/organizations`                     | ADMIN, SUPER_ADMIN     |
| GET    | `/organizations/{id}`                | any authenticated      |
| GET    | `/organizations?q=&status=`          | any authenticated      |
| PUT    | `/organizations/{id}`                | MANAGER, ADMIN, SUPER  |
| DELETE | `/organizations/{id}`                | ADMIN, SUPER_ADMIN     |

## Dashboard

| Method | Path                  | Auth   | Description                         |
|--------|-----------------------|--------|-------------------------------------|
| GET    | `/dashboard/metrics`  | bearer | Counts, growth, recent activities   |

## Pagination

All list endpoints accept Spring's standard pagination query params:

```
?page=0&size=20&sort=createdAt,desc
```

`size` is capped at 100 server-side.

## Headers

| Header               | Direction | Notes                                                |
|----------------------|-----------|------------------------------------------------------|
| `Authorization`      | request   | `Bearer <jwt>`                                       |
| `X-Correlation-Id`   | both      | Echoed back; minted if absent                        |
| `X-Content-Type-Options`, `X-Frame-Options`, `Strict-Transport-Security` | response | Set by SecurityFilterChain |

## Error codes

| Code                  | HTTP | When                                              |
|-----------------------|------|---------------------------------------------------|
| `VALIDATION_ERROR`    | 400  | Bean Validation failures                          |
| `MALFORMED_JSON`      | 400  | Request body cannot be parsed                     |
| `INVALID_CREDENTIALS` | 401  | Bad password / disabled user                      |
| `INVALID_TOKEN`       | 401  | JWT or refresh token is invalid/expired/revoked   |
| `UNAUTHENTICATED`     | 401  | No or bad Authorization header                    |
| `FORBIDDEN`           | 403  | Authenticated but role is insufficient            |
| `RESOURCE_NOT_FOUND`  | 404  | Aggregate not found                               |
| `DUPLICATE_RESOURCE`  | 409  | Uniqueness constraint violated                    |
| `INTERNAL_ERROR`      | 500  | Unhandled - see logs (correlation ID will match)  |
