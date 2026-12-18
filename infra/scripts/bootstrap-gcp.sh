#!/bin/bash
set -euo pipefail

PROJECT_ID=${1:?Usage: ./bootstrap-gcp.sh PROJECT_ID}
REGION="us-central1"

echo "Bootstrapping GCP project: $PROJECT_ID"

gcloud services enable \
  run.googleapis.com \
  cloudsql.googleapis.com \
  redis.googleapis.com \
  pubsub.googleapis.com \
  secretmanager.googleapis.com \
  storage.googleapis.com \
  artifactregistry.googleapis.com \
  vpcaccess.googleapis.com \
  cloudscheduler.googleapis.com \
  cloudtasks.googleapis.com \
  cloudtrace.googleapis.com \
  monitoring.googleapis.com \
  logging.googleapis.com \
  compute.googleapis.com \
  servicenetworking.googleapis.com \
  iamcredentials.googleapis.com \
  --project=$PROJECT_ID

echo "APIs enabled."

gsutil mb -p $PROJECT_ID -c STANDARD -l $REGION gs://${PROJECT_ID}-tfstate/ 2>/dev/null || echo "State bucket already exists"
gsutil versioning set on gs://${PROJECT_ID}-tfstate/
gsutil uniformbucketlevelaccess set on gs://${PROJECT_ID}-tfstate/

echo "Terraform state bucket ready."

gcloud iam workload-identity-pools create "github-pool" \
  --project=$PROJECT_ID \
  --location="global" \
  --display-name="GitHub Actions Pool" \
  2>/dev/null || echo "Pool already exists"

gcloud iam workload-identity-pools providers create-oidc "github-provider" \
  --project=$PROJECT_ID \
  --location="global" \
  --workload-identity-pool="github-pool" \
  --display-name="GitHub Actions OIDC" \
  --attribute-mapping="google.subject=assertion.sub,attribute.actor=assertion.actor,attribute.repository=assertion.repository" \
  --issuer-uri="https://token.actions.githubusercontent.com" \
  2>/dev/null || echo "Provider already exists"

echo "Workload Identity Federation configured."
echo ""
echo "Bootstrap complete! Run Terraform to provision resources:"
echo "  cd infra/terraform/environments/dev"
echo "  terraform init"
echo "  terraform plan -var='project_id=$PROJECT_ID'"
echo "  terraform apply"
