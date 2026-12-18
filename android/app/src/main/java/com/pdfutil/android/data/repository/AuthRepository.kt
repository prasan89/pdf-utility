package com.pdfutil.android.data.repository

import com.pdfutil.android.data.local.TokenDataStore
import com.pdfutil.android.data.model.AuthResponse
import com.pdfutil.android.data.model.LoginRequest
import com.pdfutil.android.data.model.RegisterRequest
import com.pdfutil.android.data.remote.ApiService
import javax.inject.Inject
import javax.inject.Singleton

sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(val message: String, val code: String? = null) : Result<Nothing>()
}

@Singleton
class AuthRepository @Inject constructor(
    private val apiService: ApiService,
    private val tokenDataStore: TokenDataStore
) {
    suspend fun login(email: String, password: String): Result<AuthResponse> {
        return try {
            val response = apiService.login(LoginRequest(email, password))
            if (response.isSuccessful) {
                val auth = response.body()!!
                tokenDataStore.saveTokens(auth.accessToken, auth.refreshToken, auth.email, auth.userId)
                Result.Success(auth)
            } else {
                Result.Error("Invalid email or password")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun register(email: String, password: String, displayName: String?): Result<AuthResponse> {
        return try {
            val response = apiService.register(RegisterRequest(email, password, displayName))
            if (response.isSuccessful) {
                val auth = response.body()!!
                tokenDataStore.saveTokens(auth.accessToken, auth.refreshToken, auth.email, auth.userId)
                Result.Success(auth)
            } else {
                Result.Error("Registration failed")
            }
        } catch (e: Exception) {
            Result.Error(e.message ?: "Network error")
        }
    }

    suspend fun logout(): Result<Unit> {
        return try {
            val refreshToken = tokenDataStore.getRefreshToken()
            if (refreshToken != null) {
                apiService.logout(mapOf("refreshToken" to refreshToken))
            }
            tokenDataStore.clearTokens()
            Result.Success(Unit)
        } catch (e: Exception) {
            tokenDataStore.clearTokens()
            Result.Error(e.message ?: "Logout failed")
        }
    }

    val isLoggedIn = tokenDataStore.isLoggedInFlow
}
