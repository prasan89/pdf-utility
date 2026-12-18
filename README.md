# PDF Utility

A production-grade PDF SaaS platform built on Google Cloud Platform.

## Architecture

- **Frontend**: Next.js 14 + TypeScript + Tailwind CSS → Cloud Run
- **Backend**: Java 21 + Spring Boot 3.3 → Cloud Run (API + Worker)
- **Database**: Cloud SQL PostgreSQL 15
- **Cache**: Memorystore Redis 7
- **Queue**: Cloud Pub/Sub
- **Storage**: Google Cloud Storage
- **CI/CD**: GitHub Actions → Artifact Registry → Cloud Run

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for full details.

## Quick Start (Local)

### Prerequisites
- Docker + Docker Compose
- Java 21 (for backend development)
- Node.js 20 (for frontend development)

### Run everything locally

```bash
# Start infrastructure (PostgreSQL, Redis)
docker-compose up postgres redis -d

# Run backend
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# Run frontend
cd frontend
npm install
npm run dev
```

### Or use Docker Compose for everything:

```bash
docker-compose up --build
```

Frontend: http://localhost:3000\
Backend API: http://localhost:8080\
API Health: http://localhost:8080/actuator/health

## Project Structure

```
pdf-utility/
├── docs/              # Architecture documentation
├── backend/           # Spring Boot API + Worker
├── frontend/          # Next.js Web Application
├── android/           # Android Application
├── infra/
│   └── terraform/     # GCP Infrastructure as Code
└── .github/
    └── workflows/     # GitHub Actions CI/CD
```

## Environments

| Environment | Branch | GCP Project |
|---|---|---|
| Development | `develop` | `pdfutil-dev` |
| Staging | `main` | `pdfutil-staging` |
| Production | tag `v*.*.*` | `pdfutil-prod` |

## GCP Bootstrap

```bash
# Bootstrap a new GCP project
./infra/scripts/bootstrap-gcp.sh pdfutil-dev

# Provision infrastructure
cd infra/terraform/environments/dev
terraform init
terraform plan -var='project_id=pdfutil-dev'
terraform apply

# Set up Cloud Scheduler jobs
./infra/scripts/setup-schedulers.sh pdfutil-dev dev
```

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [GCP Architecture](docs/GCP_ARCHITECTURE.md)
- [Database Model](docs/DATABASE_MODEL.md)
- [API Contract](docs/API_CONTRACT.md)
- [Processing Pipeline](docs/PROCESSING_PIPELINE.md)
- [Deployment Strategy](docs/DEPLOYMENT_STRATEGY.md)

## GitHub Actions Secrets Required

| Secret | Description |
|---|---|
| `GCP_WIF_PROVIDER_DEV` | Workload Identity Federation provider for dev |
| `GCP_SA_EMAIL_DEV` | CI/CD service account email for dev |
| `GCP_WIF_PROVIDER_STAGING` | WIF provider for staging |
| `GCP_SA_EMAIL_STAGING` | CI/CD SA for staging |
| `GCP_WIF_PROVIDER_PROD` | WIF provider for production |
| `GCP_SA_EMAIL_PROD` | CI/CD SA for production |
