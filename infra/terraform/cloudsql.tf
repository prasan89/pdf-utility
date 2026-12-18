resource "google_sql_database_instance" "main" {
  name             = "pdf-utility-pg15-${var.environment}"
  database_version = "POSTGRES_15"
  region           = var.region
  deletion_protection = var.environment == "prod"

  settings {
    tier              = var.db_tier
    availability_type = var.environment == "prod" ? "REGIONAL" : "ZONAL"
    disk_size         = 50
    disk_autoresize   = true
    disk_autoresize_limit = 500

    backup_configuration {
      enabled            = true
      start_time         = "02:00"
      backup_retention_settings {
        retained_backups = var.environment == "prod" ? 30 : 7
      }
      transaction_log_retention_days = 7
    }

    ip_configuration {
      ipv4_enabled    = false
      private_network = google_compute_network.main.id
      require_ssl     = true
    }

    database_flags {
      name  = "max_connections"
      value = "200"
    }

    database_flags {
      name  = "log_min_duration_statement"
      value = "1000"
    }

    insights_config {
      query_insights_enabled  = true
      query_string_length     = 1024
      record_application_tags = true
      record_client_address   = false
    }
  }

  depends_on = [google_service_networking_connection.private_vpc_connection]
}

resource "google_sql_database" "pdfutil" {
  name     = "pdfutil"
  instance = google_sql_database_instance.main.name
}

resource "google_sql_user" "app_user" {
  name     = "pdfutil"
  instance = google_sql_database_instance.main.name
  password = data.google_secret_manager_secret_version.db_password.secret_data
}

data "google_secret_manager_secret_version" "db_password" {
  secret = "db-password"
}
