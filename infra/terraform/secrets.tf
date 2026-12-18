locals {
  secret_names = [
    "db-password",
    "jwt-secret",
    "jwt-refresh-secret",
    "google-oauth-client-id",
    "google-oauth-client-secret",
    "stripe-api-key",
    "stripe-webhook-secret",
    "sendgrid-api-key",
    "fcm-server-key",
    "encryption-key",
  ]
}

resource "google_secret_manager_secret" "secrets" {
  for_each  = toset(local.secret_names)
  secret_id = each.value

  replication {
    auto {}
  }
}
