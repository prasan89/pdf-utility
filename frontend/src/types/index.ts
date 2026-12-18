export type JobState =
  | 'CREATED' | 'UPLOADING' | 'QUEUED' | 'PROCESSING'
  | 'VALIDATING' | 'COMPLETED' | 'FAILED' | 'CANCELLED' | 'EXPIRED';

export interface Job {
  jobId: string;
  correlationId: string;
  state: JobState;
  operation: string;
  progress?: number;
  outputFileId?: string;
  downloadUrl?: string;
  downloadUrlExpiresAt?: string;
  processingMs?: number;
  errorCode?: string;
  errorMessage?: string;
  createdAt: string;
  completedAt?: string;
  parameters?: Record<string, unknown>;
}

export interface FileRecord {
  id: string;
  originalName: string;
  contentType: string;
  sizeBytes: number;
  pageCount?: number;
  scanStatus: string;
  expiresAt?: string;
  createdAt: string;
}

export interface UploadedFile {
  fileId: string;
  originalName: string;
  sizeBytes: number;
  contentType: string;
}

export interface PaginatedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ApiError {
  error: {
    code: string;
    message: string;
    requestId: string;
    timestamp: string;
  };
}

export type PdfOperation =
  | 'MERGE' | 'SPLIT' | 'COMPRESS' | 'ROTATE' | 'ORGANIZE'
  | 'DELETE_PAGES' | 'EXTRACT_PAGES'
  | 'JPG_TO_PDF' | 'PDF_TO_JPG' | 'PDF_TO_PNG'
  | 'CROP' | 'WATERMARK' | 'METADATA' | 'PROTECT' | 'UNLOCK'
  | 'OCR'
  | 'PDF_TO_WORD' | 'PDF_TO_EXCEL' | 'PDF_TO_POWERPOINT'
  | 'WORD_TO_PDF' | 'EXCEL_TO_PDF' | 'POWERPOINT_TO_PDF'
  | 'HTML_TO_PDF' | 'REPAIR' | 'COMPARE' | 'REDACT' | 'FORMS' | 'SIGN';

export interface ToolDefinition {
  id: PdfOperation;
  title: string;
  description: string;
  icon: string;
  color: string;
  acceptedFormats: string[];
  category: string;
}
