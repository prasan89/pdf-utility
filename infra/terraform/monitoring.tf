resource "google_monitoring_alert_policy" "api_error_rate" {
  display_name = "[${var.environment}] API Error Rate > 1%"
  combiner     = "OR"

  conditions {
    display_name = "Error rate"
    condition_threshold {
      filter          = "resource.type=\"cloud_run_revision\" AND metric.type=\"run.googleapis.com/request_count\" AND metric.labels.response_code_class!=\"2xx\""
      duration        = "300s"
      comparison      = "COMPARISON_GT"
      threshold_value = 0.01
      aggregations {
        alignment_period   = "60s"
        per_series_aligner = "ALIGN_RATE"
      }
    }
  }

  notification_channels = var.environment == "prod" ? [google_monitoring_notification_channel.pagerduty[0].name] : []
  severity              = "WARNING"
}

resource "google_monitoring_alert_policy" "worker_queue_depth" {
  display_name = "[${var.environment}] Worker queue depth > 100"
  combiner     = "OR"

  conditions {
    display_name = "Pub/Sub subscription backlog"
    condition_threshold {
      filter          = "resource.type=\"pubsub_subscription\" AND resource.labels.subscription_id=\"pdf-jobs-worker-sub-${var.environment}\" AND metric.type=\"pubsub.googleapis.com/subscription/num_undelivered_messages\""
      duration        = "60s"
      comparison      = "COMPARISON_GT"
      threshold_value = 100
      aggregations {
        alignment_period   = "60s"
        per_series_aligner = "ALIGN_MEAN"
      }
    }
  }

  severity = "CRITICAL"
}

resource "google_monitoring_notification_channel" "pagerduty" {
  count        = var.environment == "prod" ? 1 : 0
  display_name = "PagerDuty"
  type         = "pagerduty"
  labels = {
    service_key = "placeholder-replace-with-real-key"
  }
}
