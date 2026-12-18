# Processing Pipeline

## Overview

Heavy PDF processing is fully decoupled from API request threads.
No blocking I/O or CPU-intensive work happens inside the API service.

---

## Component Roles

| Component | Role |
|---|---|
| API service | Accept job request, validate, create DB record, publish to Pub/Sub, return job ID |
| Pub/Sub `pdf-jobs` | Durable queue with at-least-once delivery |
| Worker service | Pull from Pub/Sub, download file, process, upload result, update DB |
| Pub/Sub `job-events` | Worker publishes completion events |
| Notification consumer | API service subscribes, sends SSE/email/FCM |

---

## Step-by-Step Flow

### 1. Client requests upload URL
```
POST /api/v1/files/upload-url
→ API generates signed GCS PUT URL (15-min expiry)
→ Returns { uploadUrl, objectKey }
```

### 2. Client uploads file
```
PUT {uploadUrl}    ← direct to GCS, bypasses API
→ GCS stores in uploads bucket
```

### 3. Client registers file
```
POST /api/v1/files  { objectKey }
→ API validates: MIME type (magic bytes), size, scan trigger
→ Creates files record
→ Returns { fileId }
```

### 4. Client creates job
```
POST /api/v1/jobs  { operation, inputFileIds, parameters, idempotencyKey }
→ API checks idempotency (Redis key: idempotency:{userId}:{key})
→ Validates plan limits (file size, job count, operation access)
→ Creates processing_jobs record (state: CREATED)
→ Publishes Pub/Sub message to pdf-jobs:
    {
      "jobId": "uuid",
      "correlationId": "uuid",
      "userId": "uuid",
      "operation": "MERGE",
      "inputFileIds": [...],
      "parameters": {...},
      "priority": 3,
      "publishedAt": "..."
    }
→ Updates job state: CREATED → QUEUED
→ Returns { jobId, correlationId, state: QUEUED }
```

### 5. Worker processes job

Worker service runs a Pub/Sub pull loop with concurrency=1:

```
Pull message from pdf-jobs subscription
→ Parse job message
→ Check: is job still QUEUED in DB? (deduplication)
→ Acquire distributed lock: Redis SETNX lock:job:{jobId} {workerId} EX 330
→ Update job: state=PROCESSING, worker_id={instanceId}
→ Download input files from GCS → /tmp/{jobId}/
→ Validate inputs (file integrity, format check)
→ Execute processor (PDFBox / Ghostscript / LibreOffice / Tesseract)
   - Runs in subprocess with timeout: MAX_PROCESSING_TIME
   - No shell interpolation: ProcessBuilder with explicit arg list
→ state → VALIDATING
→ Validate output (min size, PDF/A validity if applicable)
→ Upload result to GCS results bucket
→ Create files record for result
→ Update job: state=COMPLETED, output_file_id={resultFileId}
→ Cleanup /tmp/{jobId}/
→ Publish to job-events topic
→ ACK Pub/Sub message
→ Release Redis lock
```

### 6. Worker error handling

```
Exception during processing:
→ retry_count < max_retries:
    - NACK message (Pub/Sub re-delivers with backoff)
    - Update job: retry_count++, state=QUEUED
    - Log structured error
→ retry_count >= max_retries:
    - Update job: state=FAILED, error_code, error_message
    - ACK message (prevent DLQ storm)
    - Pub/Sub DLQ receives original message for ops investigation
    - Publish FAILED event to job-events

Timeout (processing exceeds MAX_PROCESSING_TIME):
→ Kill subprocess
→ Update job: state=FAILED, error_code=TIMEOUT
→ Same retry logic as above
```

### 7. Notification delivery

```
API notification thread subscribes to job-events:
→ Look up job owner
→ Push SSE event to open /sse/jobs/{jobId} streams
→ If no SSE connection: mark notification in DB
→ If user has email notifications enabled: enqueue email via Cloud Tasks
→ If user has FCM token (mobile): send FCM push
```

---

## Idempotency

- Client provides `idempotencyKey` (UUID, client-generated)
- API stores: Redis `idempotency:{userId}:{key}` → `{jobId}` with TTL 24h
- If key exists: return existing job (no duplicate creation)
- Worker checks job is still QUEUED before processing (handles Pub/Sub redelivery)
- Distributed lock prevents two worker instances processing same job

---

## Dead Letter Queue

Pub/Sub subscription config:
- Max delivery attempts: 5
- DLQ topic: `pdf-jobs-dlq`

DLQ consumer (lightweight Cloud Run Job, scheduled hourly):
- Reads DLQ messages
- Marks corresponding jobs as FAILED
- Logs with Cloud Error Reporting
- Sends ops alert

---

## Cancellation

```
DELETE /api/v1/jobs/{id}
→ If state=QUEUED: update state=CANCELLED, ACK next delivery
→ If state=PROCESSING: set cancellation flag in Redis: cancel:{jobId}=1
    Worker checks this flag between processing steps
    If set: cleanup temp files, update state=CANCELLED
→ If state=COMPLETED/FAILED: 409 (cannot cancel)
```

---

## File Lifecycle in GCS

```
uploads bucket:
  Object key: uploads/{userId}/{jobId}/{originalFilename}
  Lifecycle: delete after 24h (GCS lifecycle rule)

processing-temp bucket:
  Object key: temp/{jobId}/{filename}
  Worker deletes explicitly after job; lifecycle deletes after 2h as safety net

results bucket:
  Object key: results/{userId}/{jobId}/{outputFilename}
  TTL per plan:
    FREE:     7 days
    PRO:      30 days
    BUSINESS: 90 days
  GCS lifecycle rule + DB expires_at field

user-assets bucket:
  Object key: assets/{userId}/{type}/{filename}
  No auto-expiry
```

---

## Processing Concurrency Controls

```
MAX_WORKERS=5              Max worker-service Cloud Run instances
MAX_CONCURRENT_JOBS=5      Should equal MAX_WORKERS (1 job per instance)
MAX_FILE_SIZE=524288000    500MB (overrideable per plan)
MAX_PROCESSING_TIME=300    Seconds before timeout
```

Worker service Cloud Run configuration:
- `--concurrency 1` — one request per instance
- `--max-instances ${MAX_WORKERS}`
- CPU: always-on during processing (no CPU throttling)

This prevents runaway scaling: at most MAX_WORKERS PDFs process simultaneously.

---

## Processor Interface

All PDF operations implement:

```java
public interface PdfProcessor<P extends ProcessingParameters> {
    String getOperation();
    ProcessingResult process(ProcessingContext ctx, P parameters) throws ProcessingException;
    void validate(ProcessingContext ctx, P parameters) throws ValidationException;
}
```

ProcessingContext provides:
- Input file paths
- Output directory
- Cancellation check (Supplier<Boolean>)
- Progress reporter (Consumer<Integer>)
- Correlation ID for logging

---

## Processor Implementations

| Operation | Primary Library | Fallback |
|---|---|---|
| MERGE | PDFBox | — |
| SPLIT | PDFBox | — |
| COMPRESS | Ghostscript | qpdf |
| ROTATE | PDFBox | — |
| ORGANIZE | PDFBox | — |
| DELETE_PAGES | PDFBox | — |
| EXTRACT_PAGES | PDFBox | — |
| JPG_TO_PDF | PDFBox | — |
| PDF_TO_JPG | PDFBox (PDFRenderer) | Ghostscript |
| PDF_TO_PNG | PDFBox (PDFRenderer) | Ghostscript |
| CROP | PDFBox | — |
| WATERMARK | PDFBox | — |
| METADATA | PDFBox | — |
| PROTECT | PDFBox | — |
| UNLOCK | PDFBox (known pass) / qpdf | — |
| OCR | Tesseract + OpenCV preprocessing | — |
| PDF_TO_WORD | LibreOffice headless | — |
| PDF_TO_EXCEL | LibreOffice headless | — |
| PDF_TO_POWERPOINT | LibreOffice headless | — |
| WORD_TO_PDF | LibreOffice headless | — |
| EXCEL_TO_PDF | LibreOffice headless | — |
| POWERPOINT_TO_PDF | LibreOffice headless | — |
| HTML_TO_PDF | Chromium headless | — |
| REPAIR | qpdf + PDFBox | Ghostscript |
| COMPARE | PDFBox | — |
| REDACT | PDFBox (content stream edit) | — |
| FORMS | PDFBox (AcroForm) | iText7 |
| SIGN | PDFBox (signature) | iText7 |

---

## Native Process Execution Safety

All native processes use `ProcessBuilder` with explicit argument arrays — never String.format into a shell command.

```java
// SAFE:
new ProcessBuilder("ghostscript", "-sDEVICE=pdfwrite",
    "-dCompatibilityLevel=1.4", "-dPDFSETTINGS=/ebook",
    "-o", outputPath.toString(), inputPath.toString())

// NEVER:
Runtime.getRuntime().exec("ghostscript ... " + userFilename)
```

Execution timeout:
- ProcessBuilder → Process.waitFor(timeout, TimeUnit.SECONDS)
- If timeout: process.destroyForcibly()

Input paths: always generated UUIDs in /tmp, never user-supplied filenames in paths.
