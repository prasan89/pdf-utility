variable "project_id" {
  description = "GCP project ID"
  type        = string
}

variable "region" {
  description = "GCP region"
  type        = string
  default     = "us-central1"
}

variable "environment" {
  description = "Environment: dev, staging, prod"
  type        = string
}

variable "max_workers" {
  description = "Maximum worker Cloud Run instances"
  type        = number
  default     = 5
}

variable "max_api_instances" {
  description = "Maximum API Cloud Run instances"
  type        = number
  default     = 10
}

variable "db_tier" {
  description = "Cloud SQL tier"
  type        = string
  default     = "db-f1-micro"
}

variable "redis_memory_gb" {
  description = "Memorystore Redis memory size"
  type        = number
  default     = 1
}
