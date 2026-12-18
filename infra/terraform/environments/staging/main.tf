module "pdf_utility" {
  source = "../../"

  project_id        = "pdfutil-staging"
  environment       = "staging"
  region            = "us-central1"
  max_workers       = 5
  max_api_instances = 10
  db_tier           = "db-n1-standard-1"
  redis_memory_gb   = 1
}
