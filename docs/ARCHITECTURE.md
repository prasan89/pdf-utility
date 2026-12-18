# PDF Utility Platform — System Architecture

## Overview

A production-grade PDF SaaS platform offering 30+ PDF operations via Web, Android, and Public API.
All infrastructure runs on **Google Cloud Platform (GCP)**.

---

## Logical Modules

| Module | Responsibility |
|---|---|
| `api` | HTTP entry point, request routing, rate limiting, CORS |
| `auth` | JWT issuance, Google OAuth, session management |
| `users` | User profiles, preferences, roles |
| `files` | GCS upload/download, signed URL generation, lifecycle |
| `pdf` | Core PDF processing: merge, split, compress, rotate, pages |
| `conversion` | Format conversion: PDF↔Office, PDF↔image, HTML→PDF |
| `ocr` | OCR via Tesseract, searchable PDF generation |
| `jobs` | Job state machine, idempotency, retry, DLQ handling |
| `billing` | Subscriptions, usage tracking, Stripe integration |
| `notifications` | Email, push, in-app notifications |
| `admin` | User management, system health, configuration |
| `analytics` | Usage analytics, job stats, revenue reporting |
| `audit` | Immutable audit event log |
| `security` | Rate limiting, abuse prevention, malware scan hooks |

All modules reside in a **single Spring Boot application** (modular monolith).
Splitting to microservices is deferred until load justifies it.

---

## Component Diagram

```
Browser / Android
       │
       ▼
  Cloud Armor (WAF + DDoS)
       │
       ▼
  Cloud CDN (static assets, cacheable API responses)
       │
       ▼
  Cloud Run — api-service  (Spring Boot, scale-to-zero)
       │
       ├─── Cloud SQL PostgreSQL (via Cloud SQL Proxy / VPC)
       ├─── Memorystore Redis (sessions, rate limiting, job cache)
       ├─── Cloud Storage (uploads, temp, results, user-assets)
       └─── Pub/Sub topics → Cloud Run worker-service
                               └─── Cloud Run Jobs (batch)
```

---

## Processing Flow

```
Client
  → POST /api/v1/jobs  (API service)
  → Client uploads file directly to GCS via signed URL
  → API creates Job record (state: CREATED → QUEUED)
  → API publishes message to Pub/Sub topic: pdf-jobs
  → Worker (Cloud Run service, pull subscription)
      → Downloads file from GCS
      → Processes (PDFBox / Ghostscript / LibreOffice / Tesseract)
      → Uploads result to GCS results bucket
      → Updates job state: PROCESSING → VALIDATING → COMPLETED / FAILED
      → Publishes completion event to Pub/Sub: job-events
  → API service (notification worker) reads job-events
      → Sends WebSocket push / email / FCM notification to client
  → Client downloads result via signed URL (never proxied through API)
```

---

## Job State Machine

```
CREATED → UPLOADING → QUEUED → PROCESSING → VALIDATING → COMPLETED
                                          └─────────────→ FAILED
QUEUED / PROCESSING → CANCELLED
COMPLETED / FAILED → EXPIRED (via scheduled cleanup)
```

---

## Pub/Sub vs Cloud Tasks Decision

| Workload | Service | Reason |
|---|---|---|
| PDF/conversion jobs | **Pub/Sub** | Fan-out needed (multiple workers), at-least-once delivery, dead-letter support, replay |
| Email notifications | **Cloud Tasks** | Exactly-once delivery, deduplication, per-task delay |
| Scheduled cleanup | **Cloud Scheduler → Cloud Tasks** | Cron-triggered, idempotent |
| Billing webhooks | **Cloud Tasks** | Ordered, retryable with backoff |

---

## Security Architecture

- All inter-service calls use **Workload Identity / service accounts** (no static keys)
- Files accessed only via **signed URLs** (15-min expiry for uploads, 1-hr for downloads)
- JWT access tokens: 15 min TTL; refresh tokens: 30-day sliding window stored in Redis
- All secrets in **Secret Manager**, injected at runtime
- VPC private networking for Cloud SQL and Memorystore
- Cloud Armor rules: geo-block, rate limit, SQL injection, XSS
- File upload: type validation (magic bytes), size limits, ClamAV integration point
- Native process execution: no shell interpolation, allowlist-based args, timeout enforcement

---

## Cost Controls

| Control | Mechanism |
|---|---|
| API service | Cloud Run min-instances=0, max-instances=10 (staging), 50 (prod) |
| Worker service | Cloud Run min-instances=0, max-instances=`MAX_WORKERS` (default 5) |
| Database | Cloud SQL shared-core (dev), 2-core (prod), connection pool via PgBouncer |
| Storage | Lifecycle: temp files deleted after 24h, processing-temp after 2h |
| Redis | Memorystore 1GB Basic tier |
| CDN | Cloud CDN for frontend static + /api/v1/tools (cacheable) |

---

## Technology Stack

| Layer | Technology |
|---|---|
| Frontend | Next.js 14, TypeScript, Tailwind CSS, shadcn/ui |
| Backend | Java 21, Spring Boot 3.3, Spring Security, Spring Data JPA |
| Database | Cloud SQL PostgreSQL 15, Flyway migrations |
| Cache | Memorystore Redis 7 |
| Queue | Pub/Sub, Cloud Tasks |
| Storage | Google Cloud Storage |
| Container | Docker, Artifact Registry |
| IaC | Terraform |
| CI/CD | GitHub Actions |
| Observability | Cloud Logging, Cloud Monitoring, Cloud Trace |
| Android | Kotlin, Jetpack Compose, Retrofit, Hilt |

---

## PDF Processing Libraries

| Library | License | Usage |
|---|---|---|
| Apache PDFBox 3.x | Apache 2.0 | Merge, split, rotate, watermark, metadata, protect, unlock, extract |
| qpdf | Apache 2.0 | Compress, repair, linearize |
| Ghostscript (AGPL) | **AGPL 3.0** | Compress (high-quality), PDF→image; must be isolated in worker, not redistributed with source |
| LibreOffice | MPL 2.0 | Office↔PDF conversion (headless) |
| Tesseract 5.x | Apache 2.0 | OCR |
| iText7 Community | AGPL 3.0 | Forms, digital signatures; AGPL applies — use only in worker process |
| OpenCV | Apache 2.0 | Image preprocessing for OCR |

> **Licensing note**: Ghostscript and iText7 are AGPL. They are used only in the isolated worker
> Cloud Run service. If commercial licensing is required, replace with PDFium (BSD) and PDFBox
> signatures respectively.
