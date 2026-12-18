output "cloud_sql_connection_name" {
  value = google_sql_database_instance.main.connection_name
}

output "redis_host" {
  value     = google_redis_instance.main.host
  sensitive = true
}

output "gcs_buckets" {
  value = {
    for k, v in google_storage_bucket.buckets : k => v.name
  }
}

output "service_account_emails" {
  value = {
    api    = google_service_account.api.email
    worker = google_service_account.worker.email
    cicd   = google_service_account.cicd.email
  }
}
