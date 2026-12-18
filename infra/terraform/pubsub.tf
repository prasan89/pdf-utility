resource "google_pubsub_topic" "pdf_jobs" {
  name = "pdf-jobs-${var.environment}"

  message_retention_duration = "86600s"
}

resource "google_pubsub_topic" "pdf_jobs_dlq" {
  name = "pdf-jobs-dlq-${var.environment}"
}

resource "google_pubsub_topic" "job_events" {
  name = "job-events-${var.environment}"
}

resource "google_pubsub_subscription" "pdf_jobs_worker" {
  name  = "pdf-jobs-worker-sub-${var.environment}"
  topic = google_pubsub_topic.pdf_jobs.name

  ack_deadline_seconds       = 300
  message_retention_duration = "604800s"

  expiration_policy {
    ttl = ""
  }

  retry_policy {
    minimum_backoff = "10s"
    maximum_backoff = "600s"
  }

  dead_letter_policy {
    dead_letter_topic     = google_pubsub_topic.pdf_jobs_dlq.id
    max_delivery_attempts = 5
  }
}

resource "google_pubsub_subscription" "job_events_api" {
  name  = "job-events-api-sub-${var.environment}"
  topic = google_pubsub_topic.job_events.name

  ack_deadline_seconds = 30

  retry_policy {
    minimum_backoff = "5s"
    maximum_backoff = "60s"
  }
}
