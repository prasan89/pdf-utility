-- V2: Seed data

INSERT INTO roles(name, description) VALUES
  ('FREE', 'Free tier user'),
  ('PRO', 'Pro subscriber'),
  ('BUSINESS', 'Business subscriber'),
  ('ADMIN', 'Platform administrator');

INSERT INTO plans(name, display_name, price_monthly, price_yearly,
                  max_file_size_bytes, max_files_per_job, max_jobs_per_day,
                  max_storage_bytes, ocr_enabled, api_access, priority) VALUES
  ('FREE',     'Free',     0,      0,       20971520,    5,   10,  1073741824,   FALSE, FALSE, 5),
  ('PRO',      'Pro',      999,    9990,    524288000,   20,  100, 10737418240,  TRUE,  FALSE, 3),
  ('BUSINESS', 'Business', 2999,   29990,   2147483648,  100, 500, 107374182400, TRUE,  TRUE,  1);
