module "pdf_utility" {
  source = "../../"

  project_id        = "pdfutil-dev"
  environment       = "dev"
  region            = "us-central1"
  max_workers       = 3
  max_api_instances = 5
  db_tier           = "db-f1-micro"
  redis_memory_gb   = 1
}
