package com.pdfutil.android.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pdfutil.android.data.model.Job
import com.pdfutil.android.data.repository.JobRepository
import com.pdfutil.android.data.repository.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistoryUiState(
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val jobs: List<Job> = emptyList(),
    val page: Int = 0,
    val hasMore: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val jobRepository: JobRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState = _uiState.asStateFlow()

    init { loadJobs(reset = true) }

    fun refresh() = loadJobs(reset = true)

    fun loadMore() {
        if (_uiState.value.isLoadingMore || !_uiState.value.hasMore) return
        loadJobs(reset = false)
    }

    private fun loadJobs(reset: Boolean) {
        val page = if (reset) 0 else _uiState.value.page
        viewModelScope.launch {
            if (reset) _uiState.update { it.copy(isLoading = true, page = 0) }
            else _uiState.update { it.copy(isLoadingMore = true) }

            when (val result = jobRepository.listJobs(page = page)) {
                is Result.Success -> {
                    val newJobs = result.data.content
                    _uiState.update {
                        it.copy(
                            jobs = if (reset) newJobs else it.jobs + newJobs,
                            page = page + 1,
                            hasMore = page + 1 < result.data.totalPages,
                            isLoading = false,
                            isLoadingMore = false
                        )
                    }
                }
                is Result.Error -> _uiState.update { it.copy(error = result.message, isLoading = false, isLoadingMore = false) }
            }
        }
    }
}
