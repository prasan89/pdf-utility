package com.pdfutil.android.data.remote

import com.pdfutil.android.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("auth/refresh")
    suspend fun refresh(@Body body: Map<String, String>): Response<AuthResponse>

    @POST("auth/logout")
    suspend fun logout(@Body body: Map<String, String>): Response<Unit>

    @GET("users/me")
    suspend fun getProfile(): Response<UserProfile>

    @GET("users/me/usage")
    suspend fun getUsage(): Response<UsageStats>

    @POST("files/upload-url")
    suspend fun getUploadUrl(@Body request: UploadUrlRequest): Response<UploadUrlResponse>

    @POST("files")
    suspend fun registerFile(@Body request: RegisterFileRequest): Response<FileRecord>

    @GET("files")
    suspend fun listFiles(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): Response<PaginatedResponse<FileRecord>>

    @DELETE("files/{id}")
    suspend fun deleteFile(@Path("id") id: String): Response<Unit>

    @POST("jobs")
    suspend fun createJob(@Body request: CreateJobRequest): Response<Job>

    @GET("jobs")
    suspend fun listJobs(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): Response<PaginatedResponse<Job>>

    @GET("jobs/{id}")
    suspend fun getJob(@Path("id") id: String): Response<Job>

    @DELETE("jobs/{id}")
    suspend fun cancelJob(@Path("id") id: String): Response<Unit>

    @GET("jobs/{id}/result-url")
    suspend fun getResultUrl(@Path("id") id: String): Response<Map<String, String>>
}
