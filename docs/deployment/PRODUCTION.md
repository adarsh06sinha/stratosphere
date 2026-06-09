# Production Deployment

This guide assumes a Kubernetes target (EKS / GKE / AKS) with:
- An ingress controller (nginx-ingress recommended)
- cert-manager for TLS certificates
- An external secret manager (AWS Secrets Manager / Vault / etc.)
- A managed Postgres (RDS / Cloud SQL / Aiven) and Redis (Elasticache / Memorystore)

## 1. Build & publish the image

```bash
# Local
docker build -t ghcr.io/your-org/stratosphere-backend:0.1.0 backend/
docker push ghcr.io/your-org/stratosphere-backend:0.1.0
```

Or rely on the GitHub Actions workflow `.github/workflows/docker-image.yml`
which builds multi-arch images and pushes on every push to `main` / tag.

## 2. Provision data plane

| Component  | Recommended size (medium SaaS)                |
|------------|-----------------------------------------------|
| Postgres   | RDS db.m6g.large, gp3 100 GB, Multi-AZ        |
| Redis      | Elasticache cache.t4g.small, 2-node cluster   |
| Backend    | 3 pods × 1 vCPU / 1 GB, HPA up to 12          |

Create the database + role:

```sql
CREATE DATABASE stratosphere;
CREATE USER stratosphere WITH ENCRYPTED PASSWORD '<strong-password>';
GRANT ALL PRIVILEGES ON DATABASE stratosphere TO stratosphere;
```

Flyway will create all schema on first boot.

## 3. Configure secrets

Stratosphere reads these env vars (do NOT bake them into the image):

| Var                              | Required | Notes                                  |
|----------------------------------|----------|----------------------------------------|
| `STRATOSPHERE_DB_URL`            | yes      | `jdbc:postgresql://host:5432/db`        |
| `STRATOSPHERE_DB_USER`           | yes      |                                        |
| `STRATOSPHERE_DB_PASSWORD`       | yes      |                                        |
| `STRATOSPHERE_REDIS_HOST`        | yes      |                                        |
| `STRATOSPHERE_REDIS_PORT`        | yes      | Usually 6379                           |
| `STRATOSPHERE_REDIS_PASSWORD`    | no       | If your Redis requires auth            |
| `STRATOSPHERE_JWT_SECRET`        | yes      | ≥32 bytes. Rotate periodically.        |
| `STRATOSPHERE_MAIL_HOST`         | yes      | SES / SendGrid / etc.                  |
| `STRATOSPHERE_MAIL_PORT`         | yes      |                                        |
| `STRATOSPHERE_MAIL_USER`         | yes      |                                        |
| `STRATOSPHERE_MAIL_PASSWORD`     | yes      |                                        |
| `STRATOSPHERE_EMAIL_ENABLED`     | no       | `true` to enable real email send       |
| `STRATOSPHERE_CORS_ORIGINS`      | yes      | Comma-separated list                   |
| `SPRING_PROFILES_ACTIVE`         | yes      | `prod`                                 |

Provision them via External Secrets Operator pointing at your secret manager.

## 4. Deploy with Helm

```bash
helm upgrade --install stratosphere infra/helm/stratosphere \
  --namespace stratosphere --create-namespace \
  --set image.tag=0.1.0 \
  --set ingress.host=api.example.com \
  --set secrets.databaseUrl="jdbc:postgresql://prod-db:5432/stratosphere" \
  --set secrets.databaseUser="stratosphere" \
  --set secrets.databasePassword="$(aws secretsmanager get-secret-value --secret-id strat-db-pw --query SecretString --output text)" \
  --set secrets.jwtSecret="$(aws secretsmanager get-secret-value --secret-id strat-jwt --query SecretString --output text)"
```

Or apply the raw manifests in `infra/kubernetes/` (be sure to swap the
placeholder values in `10-config.yaml` first).

## 5. Post-deploy checklist

- [ ] Rotate the seeded `admin@stratosphere.local` password
- [ ] Confirm Prometheus is scraping `/actuator/prometheus`
- [ ] Confirm Grafana dashboards exist (import dashboards under `infra/observability/` once created)
- [ ] Confirm Nginx / Ingress sets HSTS + `X-Frame-Options: DENY`
- [ ] Confirm DB backups are enabled (RDS automated backups, 7-day retention)
- [ ] Run a smoke test:
  ```bash
  curl -fsS https://api.example.com/actuator/health/liveness
  ```

## 6. Rollback

```bash
helm rollback stratosphere 0
```

The DB schema only moves forward (Flyway), so application rollbacks
require migrations to remain backward-compatible. Follow the rule:

> Add → deploy → backfill → remove. Never rename or drop in one step.

## 7. Observability

| Source       | How                                                           |
|--------------|---------------------------------------------------------------|
| Logs         | Pods emit JSON (logback-spring.xml). Ship via Fluent Bit/Loki |
| Metrics      | `/actuator/prometheus` — annotated for scrape                 |
| Traces       | Wire OpenTelemetry SDK (TODO) and export to Tempo / Jaeger    |
| Dashboards   | See `infra/observability/grafana-*.json` (TODO scaffold)      |

## 8. Disaster recovery

- **DB:** RDS snapshots, point-in-time restore up to 7 days.
- **Tokens:** Refresh tokens are short-lived (7d) and revocable. Mass revoke:
  ```sql
  UPDATE refresh_tokens SET revoked = true;
  ```
- **JWT secret rotation:** Roll the secret, deploy, then expect all existing
  access tokens to fail their next request. Clients refresh via refresh token,
  which forces a new access token signed by the new key.
