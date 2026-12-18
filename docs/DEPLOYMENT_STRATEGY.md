# Deployment Strategy

## Environments

| Environment | GCP Project | Branch | Auto-deploy |
|---|---|---|---|
| Development | pdfutil-dev | `develop` | On push |
| Staging | pdfutil-staging | `main` | On push |
| Production | pdfutil-prod | `main` + tag `v*.*.*` | Manual approval |

---

## Branching Strategy

```
main          ← production-ready, protected
develop       ← integration, auto-deploys to dev
feature/*     ← feature branches, PR to develop
hotfix/*      ← critical fixes, PR to main + backport to develop
```

---

## CI/CD Pipeline (GitHub Actions)

### On every PR

```yaml
jobs:
  test:
    - Checkout
    - Set up Java 21, Node 20
    - Run backend unit tests (Maven)
    - Run backend integration tests (Testcontainers)
    - Run frontend lint + type check
    - Run frontend unit tests (Jest)
    - Upload test results
    - Security scan (Trivy on Dockerfiles, OWASP dependency check)
```

### On push to develop → deploy to dev

```yaml
jobs:
  build-and-deploy:
    - Run tests (above)
    - Authenticate to GCP (Workload Identity Federation, no keys)
    - Build Docker images (api, worker, frontend)
    - Push to Artifact Registry
    - Deploy api-service to Cloud Run (dev)
    - Deploy worker-service to Cloud Run (dev)
    - Deploy frontend-service to Cloud Run (dev)
    - Run smoke tests
```

### On push to main → deploy to staging, then prod (with approval)

```yaml
jobs:
  staging:
    - Build + push images (tagged with git SHA)
    - Deploy to staging Cloud Run services
    - Run integration test suite against staging
    - Run end-to-end tests (Playwright)

  production:
    needs: staging
    environment: production  # requires GitHub reviewer approval
    - Deploy same SHA images to production Cloud Run services
    - Run production smoke tests
    - Create GitHub release
```

---

## Docker Images

### api service

```dockerfile
FROM eclipse-temurin:21-jre-alpine
COPY target/api.jar app.jar
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
```

### worker service

```dockerfile
FROM eclipse-temurin:21-jre-bookworm
RUN apt-get update && apt-get install -y \
    ghostscript qpdf libreoffice tesseract-ocr \
    tesseract-ocr-eng chromium && \
    rm -rf /var/lib/apt/lists/*
COPY target/worker.jar app.jar
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
```

### frontend

```dockerfile
FROM node:20-alpine AS builder
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM node:20-alpine
WORKDIR /app
COPY --from=builder /app/.next/standalone ./
COPY --from=builder /app/.next/static ./.next/static
COPY --from=builder /app/public ./public
EXPOSE 3000
CMD ["node", "server.js"]
```

---

## Terraform Infrastructure

Directory: `infra/terraform/`

Modules:
- `modules/cloud-run` — Cloud Run service definition
- `modules/cloud-sql` — PostgreSQL instance
- `modules/pubsub` — Topics + subscriptions
- `modules/storage` — GCS buckets + lifecycle
- `modules/vpc` — VPC + subnets + connectors
- `modules/secrets` — Secret Manager resources
- `modules/monitoring` — Alerts + dashboards

Environments:
- `environments/dev/`
- `environments/staging/`
- `environments/prod/`

State: Google Cloud Storage backend (`{project}-tfstate` bucket)

---

## Database Migrations

Flyway runs automatically on API startup (`spring.flyway.enabled=true`).

Migration files: `src/main/resources/db/migration/V{n}__{description}.sql`

In production:
- Flyway runs in `validate` mode on worker (read-only check)
- Flyway runs in `migrate` mode on API service startup
- Baseline version protected; repairs require ops approval

---

## Environment Configuration

All secrets injected from Secret Manager at startup:
```yaml
# application.yml (non-secret configuration only)
spring:
  datasource:
    url: ${DB_URL}          # injected env var from Cloud Run
  data:
    redis:
      host: ${REDIS_HOST}
app:
  gcs:
    project-id: ${GCP_PROJECT_ID}
  workers:
    max-instances: ${MAX_WORKERS:5}
    max-file-size: ${MAX_FILE_SIZE:524288000}
    max-processing-time: ${MAX_PROCESSING_TIME:300}
```

Secrets (from Secret Manager → Cloud Run secret env):
- `DB_PASSWORD`
- `JWT_SECRET`
- `STRIPE_API_KEY`
- etc.

---

## Zero-Downtime Deployment

Cloud Run handles zero-downtime automatically via traffic splitting:

```
Deploy new revision
→ 0% traffic initially
→ Health check passes
→ 100% traffic switch
→ Old revision scales to zero
```

For database migrations:
- Only backward-compatible migrations in normal deploys
- Breaking changes require: add-new + dual-write + cut-over + remove-old pattern

---

## Rollback Procedure

```bash
# Cloud Run rollback (instant — just shift traffic)
gcloud run services update-traffic api-service \
  --to-revisions=PREV_REVISION=100 \
  --region=us-central1

# Database rollback
# Flyway undo scripts for each migration (maintained in db/undo/)
```

---

## Monitoring and Alerts

Alert policies (Cloud Monitoring):
- Error rate > 1% over 5 min → PagerDuty P2
- p99 latency > 5s over 5 min → PagerDuty P3
- Worker queue depth > 100 → PagerDuty P2
- Cloud SQL CPU > 80% for 10 min → Slack alert
- Storage quota > 80% → Slack alert
- Failed job rate > 5% → PagerDuty P2
- DLQ message count > 0 → PagerDuty P1

SLO targets:
- API availability: 99.9%
- Job processing success rate: 99.5%
- p99 API latency: < 500ms

---

## Security in CI/CD

- No GCP service account keys — Workload Identity Federation only
- Secrets never in code or env files — only Secret Manager
- Trivy scan on every Docker build — fail on CRITICAL CVEs
- OWASP dependency check on every Maven build
- Branch protection: required reviews + passing CI on main
- Artifact Registry: vulnerability scanning enabled
