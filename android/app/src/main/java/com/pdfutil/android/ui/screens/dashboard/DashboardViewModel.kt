package com.pdfutil.android.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pdfutil.android.data.model.Job
import com.pdfutil.android.data.model.UserProfile
import com.pdfutil.android.data.remote.ApiService
import com.pdfutil.android.data.repository.JobRepository
import com.pdfutil.android.data.repository.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val profile: UserProfile? = null,
    val recentJobs: List<Job> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val jobRepository: JobRepository,
    private val apiService: ApiService
) : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState = _uiState.asStateFlow()

    init { loadData() }

    private fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val profileResponse = apiService.getProfile()
                if (profileResponse.isSuccessful) {
                    _uiState.update { it.copy(profile = profileResponse.body()) }
                }
                when (val jobsResult = jobRepository.listJobs()) {
                    is Result.Success -> _uiState.update { it.copy(recentJobs = jobsResult.data.content.take(5), isLoading = false) }
                    is Result.Error -> _uiState.update { it.copy(error = jobsResult.message, isLoading = false) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message, isLoading = false) }
            }
        }
    }
}
