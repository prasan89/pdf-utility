module "pdf_utility" {
  source = "../../"

  project_id        = "pdfutil-prod"
  environment       = "prod"
  region            = "us-central1"
  max_workers       = 10
  max_api_instances = 50
  db_tier           = "db-n2-standard-2"
  redis_memory_gb   = 4
}
