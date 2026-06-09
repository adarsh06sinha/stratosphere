# Entity-Relationship Diagram

```mermaid
erDiagram
  ORGANIZATIONS ||--o{ USERS : "employs"
  USERS         ||--o{ REFRESH_TOKENS : "issues"
  USERS         ||--o{ AUDIT_LOG : "performs"

  ORGANIZATIONS {
    string  id PK
    string  organization_name UK
    string  description
    string  status
    timestamp created_at
    timestamp updated_at
    string  created_by
    string  updated_by
    long    version
  }

  USERS {
    string  id PK
    string  first_name
    string  last_name
    string  email UK
    string  phone_number
    string  password_hash
    string  role
    string  status
    string  organization_id FK
    timestamp last_login_at
    timestamp created_at
    timestamp updated_at
    string  created_by
    string  updated_by
    long    version
  }

  REFRESH_TOKENS {
    string  id PK
    string  user_id FK
    string  token_hash UK
    timestamp expires_at
    bool    revoked
    timestamp created_at
  }

  AUDIT_LOG {
    long    id PK
    string  user_id
    string  user_email
    string  action
    string  resource_type
    string  resource_id
    string  details
    string  ip_address
    string  user_agent
    timestamp occurred_at
  }
```

## Notes

- IDs are 36-char UUIDs (string), not auto-increment - keeps services stateless and IDs portable.
- `email` and `organization_name` are unique via **functional lowercase indexes** to keep case-insensitive lookups O(log n).
- `refresh_tokens.token_hash` is a SHA-256 of the raw token - leakage of the DB does not yield usable refresh tokens.
- `audit_log` is append-only by convention; consider partitioning by month at scale.
