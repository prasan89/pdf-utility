package com.pdfutil.android.data.model

data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String,
    val expiresIn: Long,
    val userId: String,
    val email: String,
    val displayName: String?,
    val roles: List<String>
)

data class LoginRequest(val email: String, val password: String)

data class RegisterRequest(
    val email: String,
    val password: String,
    val displayName: String?
)

data class Job(
    val jobId: String,
    val correlationId: String,
    val state: JobState,
    val operation: String,
    val progress: Int?,
    val outputFileId: String?,
    val downloadUrl: String?,
    val downloadUrlExpiresAt: String?,
    val processingMs: Long?,
    val errorCode: String?,
    val errorMessage: String?,
    val createdAt: String,
    val completedAt: String?,
    val parameters: Map<String, Any>?
)

enum class JobState {
    CREATED, UPLOADING, QUEUED, PROCESSING, VALIDATING, COMPLETED, FAILED, CANCELLED, EXPIRED
}

data class FileRecord(
    val id: String,
    val originalName: String,
    val contentType: String,
    val sizeBytes: Long,
    val pageCount: Int?,
    val scanStatus: String,
    val expiresAt: String?,
    val createdAt: String
)

data class UploadUrlRequest(
    val filename: String,
    val contentType: String,
    val sizeBytes: Long
)

data class UploadUrlResponse(
    val uploadUrl: String,
    val objectKey: String,
    val expiresAt: String
)

data class RegisterFileRequest(
    val objectKey: String,
    val originalName: String,
    val contentType: String,
    val sizeBytes: Long,
    val checksumSha256: String?
)

data class CreateJobRequest(
    val operation: String,
    val inputFileIds: List<String>,
    val parameters: Map<String, Any>,
    val idempotencyKey: String
)

data class PaginatedResponse<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Int,
    val totalPages: Int
)

data class UserProfile(
    val id: String,
    val email: String,
    val displayName: String?,
    val avatarUrl: String?,
    val roles: List<String>,
    val plan: String = "FREE"
)

data class UsageStats(
    val storageUsedBytes: Long,
    val jobsToday: Int,
    val plan: String
)

data class ApiError(
    val error: ErrorDetail
)

data class ErrorDetail(
    val code: String,
    val message: String,
    val requestId: String
)
