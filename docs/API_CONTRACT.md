# API Contract

## Base URL

```
Production:  https://api.pdfutil.app/api/v1
Staging:     https://api-staging.pdfutil.app/api/v1
```

## Authentication

All protected endpoints require: `Authorization: Bearer <access_token>`

Access token: JWT, 15-min TTL
Refresh token: opaque, 30-day sliding window

---

## Auth Endpoints

```
POST   /auth/register          Register with email+password
POST   /auth/login             Login, returns access+refresh tokens
POST   /auth/refresh           Exchange refresh token
POST   /auth/logout            Revoke refresh token
POST   /auth/logout-all        Revoke all sessions
GET    /auth/google            Redirect to Google OAuth
GET    /auth/google/callback   OAuth callback
POST   /auth/forgot-password   Send reset email
POST   /auth/reset-password    Confirm reset with token
POST   /auth/verify-email      Verify email with token
```

---

## User Endpoints

```
GET    /users/me               Current user profile
PATCH  /users/me               Update profile
DELETE /users/me               Delete account (soft)
GET    /users/me/usage         Current usage stats
GET    /users/me/sessions      Active sessions
DELETE /users/me/sessions/{id} Revoke session
```

---

## Files Endpoints

```
POST   /files/upload-url       Get signed GCS upload URL
POST   /files                  Register uploaded file (after GCS upload)
GET    /files                  List user files (paginated)
GET    /files/{id}             File metadata
DELETE /files/{id}             Delete file
GET    /files/{id}/download-url Get signed download URL
POST   /files/{id}/share       Create share link
GET    /files/shared/{token}   Resolve share link → download URL
```

### POST /files/upload-url Request
```json
{
  "filename": "document.pdf",
  "contentType": "application/pdf",
  "sizeBytes": 2048576
}
```

### POST /files/upload-url Response
```json
{
  "uploadUrl": "https://storage.googleapis.com/...",
  "objectKey": "uploads/{userId}/{uuid}/document.pdf",
  "expiresAt": "2025-01-01T12:15:00Z"
}
```

---

## Jobs Endpoints

```
POST   /jobs                   Create processing job
GET    /jobs                   List jobs (paginated)
GET    /jobs/{id}              Job status + result
DELETE /jobs/{id}              Cancel job
GET    /jobs/{id}/events       Job event log
GET    /jobs/{id}/result-url   Signed download URL for result
```

### POST /jobs Request
```json
{
  "operation": "MERGE",
  "inputFileIds": ["uuid1", "uuid2"],
  "parameters": {
    "outputFilename": "merged.pdf"
  },
  "idempotencyKey": "client-generated-uuid"
}
```

### POST /jobs Response
```json
{
  "jobId": "uuid",
  "correlationId": "uuid",
  "state": "QUEUED",
  "operation": "MERGE",
  "createdAt": "2025-01-01T12:00:00Z",
  "estimatedSeconds": 5
}
```

### GET /jobs/{id} Response
```json
{
  "jobId": "uuid",
  "correlationId": "uuid",
  "state": "COMPLETED",
  "operation": "MERGE",
  "progress": 100,
  "outputFileId": "uuid",
  "downloadUrl": "https://storage.googleapis.com/...",
  "downloadUrlExpiresAt": "2025-01-01T13:00:00Z",
  "processingMs": 1240,
  "createdAt": "...",
  "completedAt": "..."
}
```

---

## PDF Operations

All operations follow this pattern: create a job, poll or receive webhook.

### Operations (operation field values)

| Value | Description |
|---|---|
| `MERGE` | Merge multiple PDFs |
| `SPLIT` | Split PDF into parts |
| `COMPRESS` | Compress/optimize PDF |
| `ROTATE` | Rotate pages |
| `ORGANIZE` | Reorder/arrange pages |
| `DELETE_PAGES` | Remove specific pages |
| `EXTRACT_PAGES` | Extract page range to new PDF |
| `JPG_TO_PDF` | Convert images to PDF |
| `PDF_TO_JPG` | Convert PDF pages to JPEG |
| `PDF_TO_PNG` | Convert PDF pages to PNG |
| `CROP` | Crop page margins |
| `WATERMARK` | Add text/image watermark |
| `METADATA` | Edit PDF metadata |
| `PROTECT` | Password-protect PDF |
| `UNLOCK` | Remove PDF password |
| `OCR` | Apply OCR to scanned PDF |
| `PDF_TO_WORD` | Convert PDF to DOCX |
| `PDF_TO_EXCEL` | Convert PDF to XLSX |
| `PDF_TO_POWERPOINT` | Convert PDF to PPTX |
| `WORD_TO_PDF` | Convert DOCX to PDF |
| `EXCEL_TO_PDF` | Convert XLSX to PDF |
| `POWERPOINT_TO_PDF` | Convert PPTX to PDF |
| `HTML_TO_PDF` | Convert HTML to PDF |
| `REPAIR` | Repair corrupted PDF |
| `COMPARE` | Compare two PDFs, return diff |
| `REDACT` | Redact sensitive content |
| `FORMS` | Fill PDF form fields |
| `SIGN` | Apply digital signature |

### Operation Parameters

#### MERGE
```json
{ "outputFilename": "merged.pdf" }
```

#### SPLIT
```json
{
  "mode": "BY_PAGES",        // BY_PAGES | FIXED_RANGE | BY_BOOKMARKS
  "pages": [[1,3],[4,6]],    // for BY_PAGES
  "every": 5                  // for FIXED_RANGE: split every N pages
}
```

#### COMPRESS
```json
{
  "quality": "RECOMMENDED",  // LOW | RECOMMENDED | EXTREME
  "dpi": 150
}
```

#### ROTATE
```json
{ "degrees": 90, "pages": [1, 3, 5] }  // pages: null = all
```

#### PROTECT
```json
{
  "userPassword": "secret",
  "ownerPassword": "ownerpass",
  "permissions": ["PRINT", "COPY"]
}
```

#### WATERMARK
```json
{
  "text": "CONFIDENTIAL",
  "opacity": 0.3,
  "rotation": -45,
  "fontSize": 60,
  "color": "#FF0000",
  "pages": null               // null = all pages
}
```

#### OCR
```json
{
  "language": "eng",
  "outputType": "SEARCHABLE_PDF",  // SEARCHABLE_PDF | TEXT | HOCR
  "dpi": 300
}
```

---

## Billing Endpoints

```
GET    /billing/plans          List available plans
GET    /billing/subscription   Current subscription
POST   /billing/subscribe      Start subscription (returns Stripe session URL)
POST   /billing/portal         Open Stripe billing portal
POST   /billing/webhooks       Stripe webhook (no auth, verified by signature)
GET    /billing/invoices       Invoice history
```

---

## Notifications Endpoints

```
GET    /notifications          List notifications (paginated)
POST   /notifications/read-all Mark all as read
PATCH  /notifications/{id}/read Mark one as read
DELETE /notifications/{id}     Delete notification
```

---

## Admin Endpoints (requires ADMIN role)

```
GET    /admin/users            List all users
GET    /admin/users/{id}       User detail
PATCH  /admin/users/{id}       Update user (role, status)
DELETE /admin/users/{id}       Hard-delete user
GET    /admin/jobs             All jobs (filterable)
POST   /admin/jobs/{id}/cancel Force-cancel job
GET    /admin/stats            Platform stats (DAU, jobs/day, storage)
GET    /admin/audit            Audit log
POST   /admin/announcements    System announcement
```

---

## Public API (api_access plan feature)

```
All endpoints under /api/v1/public/* require API key:
  X-API-Key: {key}

POST   /public/jobs            Same as /jobs
GET    /public/jobs/{id}       Same as /jobs/{id}
GET    /public/jobs/{id}/result-url
POST   /public/files/upload-url
```

---

## Error Response Format

```json
{
  "error": {
    "code": "FILE_TOO_LARGE",
    "message": "File size 150MB exceeds your plan limit of 20MB",
    "details": {},
    "requestId": "req_abc123",
    "timestamp": "2025-01-01T12:00:00Z"
  }
}
```

## Error Codes

| Code | HTTP Status |
|---|---|
| `UNAUTHORIZED` | 401 |
| `FORBIDDEN` | 403 |
| `NOT_FOUND` | 404 |
| `FILE_TOO_LARGE` | 413 |
| `UNSUPPORTED_FILE_TYPE` | 415 |
| `PLAN_LIMIT_EXCEEDED` | 429 |
| `RATE_LIMIT_EXCEEDED` | 429 |
| `JOB_ALREADY_EXISTS` | 409 |
| `INVALID_PARAMETER` | 400 |
| `INTERNAL_ERROR` | 500 |
| `SERVICE_UNAVAILABLE` | 503 |

---

## Pagination

All list endpoints accept:
```
?page=0&size=20&sort=createdAt,desc
```

Response wrapper:
```json
{
  "content": [...],
  "page": 0,
  "size": 20,
  "totalElements": 150,
  "totalPages": 8
}
```

---

## WebSocket (Server-Sent Events)

```
GET /sse/jobs/{jobId}   SSE stream for real-time job status
```

Events:
```
event: job.state
data: {"state":"PROCESSING","progress":45}

event: job.complete
data: {"state":"COMPLETED","downloadUrl":"..."}

event: job.failed
data: {"state":"FAILED","errorCode":"...","errorMessage":"..."}
```
