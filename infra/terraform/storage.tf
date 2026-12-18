locals {
  buckets = {
    uploads         = { lifecycle_days = 2 }
    processing-temp = { lifecycle_days = 1 }
    results         = { lifecycle_days = 90 }
    user-assets     = { lifecycle_days = null }
    exports         = { lifecycle_days = 1 }
  }
}

resource "google_storage_bucket" "buckets" {
  for_each = local.buckets

  name          = "${var.project_id}-${each.key}"
  location      = upper(var.region)
  storage_class = "STANDARD"
  force_destroy = var.environment != "prod"

  uniform_bucket_level_access = true
  public_access_prevention    = "enforced"

  versioning {
    enabled = false
  }

  dynamic "lifecycle_rule" {
    for_each = each.value.lifecycle_days != null ? [1] : []
    content {
      condition {
        age = each.value.lifecycle_days
      }
      action {
        type = "Delete"
      }
    }
  }

  cors {
    origin          = ["*"]
    method          = ["GET", "PUT", "HEAD"]
    response_header = ["Content-Type", "Content-MD5"]
    max_age_seconds = 3600
  }
}
