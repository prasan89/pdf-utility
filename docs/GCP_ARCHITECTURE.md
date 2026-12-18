# GCP Architecture

## Project Layout

```
gcp-project-id: pdfutil-prod (production)
                pdfutil-staging
                pdfutil-dev
```

---

## Services and Regions

Primary region: **us-central1**
Secondary (DR): **us-east1** (future)

---

## Cloud Run Services

### api-service
- Image: `us-central1-docker.pkg.dev/{project}/pdf-utility/api:latest`
- CPU: 2, Memory: 2Gi
- Min instances: 0 (dev/staging), 1 (prod)
- Max instances: 10 (staging), 50 (prod)
- Concurrency: 80
- Timeout: 60s (API requests only — no long processing)
- Env vars injected from Secret Manager
- Service account: `sa-api@{project}.iam.gserviceaccount.com`

### worker-service
- Image: `us-central1-docker.pkg.dev/{project}/pdf-utility/worker:latest`
- CPU: 4, Memory: 8Gi (PDF processing is CPU/memory intensive)
- Min instances: 0
- Max instances: `MAX_WORKERS` (env, default 5)
- Concurrency: 1 (one PDF job per instance — prevents memory contention)
- Timeout: `MAX_PROCESSING_TIME` (env, default 300s)
- Service account: `sa-worker@{project}.iam.gserviceaccount.com`
- VPC connector: `vpc-connector-workers`

### frontend-service
- Image: `us-central1-docker.pkg.dev/{project}/pdf-utility/frontend:latest`
- CPU: 1, Memory: 512Mi
- Min instances: 0 (staging), 1 (prod)
- Max instances: 20
- Concurrency: 1000
- Timeout: 30s

---

## Cloud SQL

- Instance: `pdf-utility-pg15`
- Version: PostgreSQL 15
- Tier: `db-f1-micro` (dev), `db-n2-standard-2` (prod)
- Storage: 50GB SSD auto-grow to 500GB
- Backups: automated daily, 7-day retention
- High availability: disabled (dev), regional (prod)
- Flags: `max_connections=200`, `shared_buffers=256MB`
- Private IP only (VPC)
- Connection from Cloud Run via Cloud SQL Auth Proxy (sidecar) or Cloud SQL Connector

---

## Google Cloud Storage Buckets

| Bucket name pattern | Purpose | Lifecycle |
|---|---|---|
| `{project}-uploads` | Raw user uploads awaiting processing | Delete after 24h if not claimed; 48h max |
| `{project}-processing-temp` | Intermediate files during processing | Delete after 2h |
| `{project}-results` | Processed output files | Delete after 7 days (free), 30 days (pro), configurable |
| `{project}-user-assets` | Profile pictures, thumbnails | No auto-expiry |
| `{project}-exports` | Bulk exports, admin downloads | Delete after 24h |

All buckets:
- Location: `US-CENTRAL1`
- Storage class: STANDARD
- Public access: **PREVENTED** (uniform bucket-level access)
- CMEK: optional (prod)
- Versioning: disabled (cost)

---

## Memorystore for Redis

- Instance: `pdf-utility-redis`
- Version: Redis 7.0
- Tier: Basic
- Memory: 1 GB (prod), 256 MB (dev)
- Region: us-central1
- VPC: private IP only
- Uses:
  - Session store (Spring Session)
  - Rate limiting counters
  - Job status cache (short TTL)
  - Idempotency keys
  - Pub/Sub deduplication

---

## Pub/Sub Topics and Subscriptions

| Topic | Subscription | Worker | DLQ |
|---|---|---|---|
| `pdf-jobs` | `pdf-jobs-worker-sub` | worker-service | `pdf-jobs-dlq` |
| `job-events` | `job-events-api-sub` | api-service (notification thread) | `job-events-dlq` |
| `billing-events` | `billing-events-sub` | api-service | `billing-events-dlq` |
| `cleanup-jobs` | `cleanup-jobs-sub` | api-service | — |

Subscription config:
- Ack deadline: 300s (worker), 30s (api)
- Max delivery attempts: 5
- Retry policy: exponential backoff 10s → 600s
- DLQ: after 5 failed attempts

---

## Cloud Tasks Queues

| Queue | Purpose | Rate | Retry |
|---|---|---|---|
| `email-queue` | Transactional emails | 10/s | 3 attempts, 60s backoff |
| `webhook-queue` | Outbound webhooks | 5/s | 5 attempts, exponential |
| `scheduled-cleanup` | Triggered by Cloud Scheduler | 1/s | 2 attempts |

---

## Networking / VPC

```
VPC: pdf-utility-vpc
  Subnet: api-subnet        10.0.0.0/24   us-central1
  Subnet: worker-subnet     10.0.1.0/24   us-central1
  Subnet: data-subnet       10.0.2.0/24   us-central1

Serverless VPC Access connectors:
  vpc-connector-api     (for api-service → Cloud SQL, Redis)
  vpc-connector-workers (for worker-service → Cloud SQL, Redis)

Cloud NAT: for outbound internet from workers (LibreOffice font downloads, etc.)
```

---

## Cloud Armor Security Policy

Name: `pdf-utility-security-policy`

Rules:
1. Preconfigured WAF: `sqli-v33-stable`, `xss-v33-stable`, `rfi-v33-stable`
2. Rate limiting: 100 req/min per IP → 429
3. Geo-restriction: configurable blocklist
4. Adaptive Protection: enabled (prod)

Applied to: Cloud Load Balancer (prod) or Cloud Run ingress (dev)

---

## Cloud CDN

- Backend: Cloud Run frontend-service + GCS user-assets bucket
- Cache mode: `CACHE_ALL_STATIC`
- Signed URLs for private content
- Cache TTL: 1 year for versioned static assets, 5 min for API list responses

---

## IAM Service Accounts and Roles

| Service Account | Role(s) |
|---|---|
| `sa-api` | `roles/cloudsql.client`, `roles/storage.objectAdmin` (uploads/results), `roles/pubsub.publisher`, `roles/secretmanager.secretAccessor`, `roles/redis.editor` |
| `sa-worker` | `roles/storage.objectAdmin` (all buckets), `roles/cloudsql.client`, `roles/pubsub.subscriber`, `roles/pubsub.publisher` (job-events), `roles/secretmanager.secretAccessor` |
| `sa-frontend` | `roles/run.invoker` |
| `sa-cicd` | `roles/run.developer`, `roles/artifactregistry.writer`, `roles/cloudbuild.builds.editor` |

---

## Artifact Registry

- Repository: `us-central1-docker.pkg.dev/{project}/pdf-utility`
- Cleanup policy: keep last 10 tagged images, delete untagged after 7 days

---

## Observability

- **Cloud Logging**: structured JSON logs, log-based metrics for error rates
- **Cloud Monitoring**: uptime checks, alerting policies (error rate >1%, p99 latency >5s, worker queue depth >100)
- **Cloud Trace**: enabled for all Cloud Run services, sampled at 10%
- **Error Reporting**: automatic from Cloud Logging (`ERROR` level)
- **Dashboards**: custom dashboard per service + combined SLO dashboard

---

## Secret Manager Secrets

| Secret name | Content |
|---|---|
| `db-password` | Cloud SQL password |
| `jwt-secret` | JWT signing key (512-bit) |
| `jwt-refresh-secret` | Refresh token signing key |
| `google-oauth-client-id` | Google OAuth app ID |
| `google-oauth-client-secret` | Google OAuth app secret |
| `stripe-api-key` | Stripe secret key |
| `stripe-webhook-secret` | Stripe webhook signing secret |
| `sendgrid-api-key` | SendGrid email key |
| `fcm-server-key` | Firebase Cloud Messaging key |
| `encryption-key` | AES-256 key for PII fields |

---

## Cloud Scheduler Jobs

| Job | Schedule | Target |
|---|---|---|
| `cleanup-expired-files` | `0 2 * * *` | Cloud Tasks → api `/internal/cleanup/files` |
| `cleanup-expired-jobs` | `0 3 * * *` | Cloud Tasks → api `/internal/cleanup/jobs` |
| `send-usage-reports` | `0 8 * * 1` | Cloud Tasks → api `/internal/reports/weekly` |
| `subscription-renewal-check` | `0 0 * * *` | Cloud Tasks → api `/internal/billing/renewals` |
