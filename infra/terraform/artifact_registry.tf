resource "google_artifact_registry_repository" "main" {
  location      = var.region
  repository_id = "pdf-utility"
  format        = "DOCKER"
  description   = "PDF Utility Docker images"

  cleanup_policies {
    id     = "keep-last-10"
    action = "KEEP"
    most_recent_versions {
      keep_count = 10
    }
  }

  cleanup_policies {
    id     = "delete-untagged"
    action = "DELETE"
    condition {
      tag_state  = "UNTAGGED"
      older_than = "604800s"
    }
  }
}
