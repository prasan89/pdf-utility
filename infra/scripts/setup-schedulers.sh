#!/bin/bash
set -euo pipefail

PROJECT_ID=${1:?Usage: ./setup-schedulers.sh PROJECT_ID ENVIRONMENT}
ENVIRONMENT=${2:?}
REGION="us-central1"

API_URL=$(gcloud run services describe api-service \
  --region=$REGION \
  --project=$PROJECT_ID \
  --format='value(status.url)')

echo "Setting up Cloud Scheduler jobs for project $PROJECT_ID..."

gcloud scheduler jobs create http cleanup-expired-files-${ENVIRONMENT} \
  --location=$REGION \
  --project=$PROJECT_ID \
  --schedule="0 2 * * *" \
  --uri="$API_URL/internal/cleanup/files" \
  --oidc-service-account-email="sa-api-${ENVIRONMENT}@${PROJECT_ID}.iam.gserviceaccount.com" \
  --time-zone="UTC" \
  2>/dev/null || echo "Job already exists, skipping..."

gcloud scheduler jobs create http cleanup-expired-jobs-${ENVIRONMENT} \
  --location=$REGION \
  --project=$PROJECT_ID \
  --schedule="0 3 * * *" \
  --uri="$API_URL/internal/cleanup/jobs" \
  --oidc-service-account-email="sa-api-${ENVIRONMENT}@${PROJECT_ID}.iam.gserviceaccount.com" \
  --time-zone="UTC" \
  2>/dev/null || echo "Job already exists, skipping..."

gcloud scheduler jobs create http subscription-renewal-check-${ENVIRONMENT} \
  --location=$REGION \
  --project=$PROJECT_ID \
  --schedule="0 0 * * *" \
  --uri="$API_URL/internal/billing/renewals" \
  --oidc-service-account-email="sa-api-${ENVIRONMENT}@${PROJECT_ID}.iam.gserviceaccount.com" \
  --time-zone="UTC" \
  2>/dev/null || echo "Job already exists, skipping..."

echo "Scheduler jobs configured."
