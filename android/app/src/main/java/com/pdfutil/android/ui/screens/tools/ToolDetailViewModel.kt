package com.pdfutil.android.ui.screens.tools

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pdfutil.android.data.model.JobState
import com.pdfutil.android.data.repository.JobRepository
import com.pdfutil.android.data.repository.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ToolDetailUiState(
    val operation: String = "",
    val selectedUri: Uri? = null,
    val selectedFileName: String? = null,
    val isUploading: Boolean = false,
    val isProcessing: Boolean = false,
    val isCompleted: Boolean = false,
    val progress: Int? = null,
    val jobId: String? = null,
    val downloadUrl: String? = null,
    val error: String? = null
)

@HiltViewModel
class ToolDetailViewModel @Inject constructor(
    private val jobRepository: JobRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ToolDetailUiState())
    val uiState = _uiState.asStateFlow()
    private var pollJob: Job? = null

    fun setOperation(operation: String) = _uiState.update { it.copy(operation = operation) }

    fun onFileSelected(context: Context, uri: Uri) {
        val name = resolveFileName(context, uri) ?: "file.pdf"
        _uiState.update { it.copy(selectedUri = uri, selectedFileName = name, error = null) }
    }

    fun process(context: Context) {
        val state = _uiState.value
        val uri = state.selectedUri ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isUploading = true, error = null) }
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.readBytes()
                    ?: run { _uiState.update { it.copy(isUploading = false, error = "Could not read file") }; return@launch }

                val contentType = context.contentResolver.getType(uri) ?: "application/pdf"
                val fileName = state.selectedFileName ?: "file.pdf"

                when (val uploadResult = jobRepository.uploadFile(fileName, contentType, bytes.size.toLong(), bytes)) {
                    is Result.Error -> { _uiState.update { it.copy(isUploading = false, error = uploadResult.message) }; return@launch }
                    is Result.Success -> {
                        val fileId = uploadResult.data.id
                        _uiState.update { it.copy(isUploading = false, isProcessing = true) }
                        when (val jobResult = jobRepository.createJob(state.operation, listOf(fileId), emptyMap())) {
                            is Result.Error -> _uiState.update { it.copy(isProcessing = false, error = jobResult.message) }
                            is Result.Success -> {
                                val jobId = jobResult.data.jobId
                                _uiState.update { it.copy(jobId = jobId) }
                                startPolling(jobId)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isUploading = false, isProcessing = false, error = e.message) }
            }
        }
    }

    private fun startPolling(jobId: String) {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            repeat(60) {
                delay(3000L)
                when (val result = jobRepository.getJob(jobId)) {
                    is Result.Success -> {
                        val job = result.data
                        when (job.state) {
                            JobState.COMPLETED -> {
                                _uiState.update { it.copy(isProcessing = false, isCompleted = true, downloadUrl = job.downloadUrl, progress = 100) }
                                return@launch
                            }
                            JobState.FAILED, JobState.CANCELLED, JobState.EXPIRED -> {
                                _uiState.update { it.copy(isProcessing = false, error = job.errorMessage ?: "Processing failed") }
                                return@launch
                            }
                            else -> _uiState.update { it.copy(progress = job.progress) }
                        }
                    }
                    is Result.Error -> { /* keep polling */ }
                }
            }
            _uiState.update { it.copy(isProcessing = false, error = "Processing timed out. Check History for result.") }
        }
    }

    fun reset() {
        pollJob?.cancel()
        _uiState.value = ToolDetailUiState(operation = _uiState.value.operation)
    }

    override fun onCleared() { pollJob?.cancel() }

    private fun resolveFileName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            cursor.moveToFirst()
            cursor.getString(nameIndex)
        }
    }
}
