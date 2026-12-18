package com.pdfutil.android.data.repository

import com.pdfutil.android.data.model.*
import com.pdfutil.android.data.remote.ApiService
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JobRepository @Inject constructor(
    private val apiService: ApiService,
    private val okHttpClient: OkHttpClient
) {
    suspend fun uploadFile(
        filename: String,
        contentType: String,
        sizeBytes: Long,
        data: ByteArray
    ): Result<FileRecord> {
        return try {
            val urlResponse = apiService.getUploadUrl(UploadUrlRequest(filename, contentType, sizeBytes))
            if (!urlResponse.isSuccessful) return Result.Error("Failed to get upload URL")
            val uploadInfo = urlResponse.body()!!

            val uploadRequest = Request.Builder()
                .url(uploadInfo.uploadUrl)
                .put(data.toRequestBody(contentType.toMediaType()))
                .addHeader("Content-Type", contentType)
                .build()

            val uploadResponse = okHttpClient.newCall(uploadRequest).execute()
            if (!uploadResponse.isSuccessful) return Result.Error("Failed to upload file")

            val registerResponse = apiService.registerFile(
                RegisterFileRequest(uploadInfo.objectKey, filename, contentType, sizeBytes, null)
            )
            if (registerResponse.isSuccessful) {
                Result.Success(registerResponse.body()!!)
            } else {
                Result.Error("Failed to register file")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Upload failed")
        }
    }

    suspend fun createJob(operation: String, fileIds: List<String>, parameters: Map<String, Any>): Result<Job> {
        return try {
            val response = apiService.createJob(
                CreateJobRequest(
                    operation = operation,
                    inputFileIds = fileIds,
                    parameters = parameters,
                    idempotencyKey = UUID.randomUUID().toString()
                )
            )
            if (response.isSuccessful) Result.Success(response.body()!!)
            else Result.Error("Failed to create job")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun getJob(jobId: String): Result<Job> {
        return try {
            val response = apiService.getJob(jobId)
            if (response.isSuccessful) Result.Success(response.body()!!)
            else Result.Error("Job not found")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun listJobs(page: Int = 0): Result<PaginatedResponse<Job>> {
        return try {
            val response = apiService.listJobs(page = page)
            if (response.isSuccessful) Result.Success(response.body()!!)
            else Result.Error("Failed to load jobs")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun listFiles(page: Int = 0): Result<PaginatedResponse<FileRecord>> {
        return try {
            val response = apiService.listFiles(page = page)
            if (response.isSuccessful) Result.Success(response.body()!!)
            else Result.Error("Failed to load files")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }
}
