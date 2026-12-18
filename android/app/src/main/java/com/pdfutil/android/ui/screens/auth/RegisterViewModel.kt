package com.pdfutil.android.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pdfutil.android.data.repository.AuthRepository
import com.pdfutil.android.data.repository.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RegisterUiState(
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val isLoading: Boolean = false,
    val isRegistered: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState = _uiState.asStateFlow()

    fun onDisplayNameChange(name: String) = _uiState.update { it.copy(displayName = name) }
    fun onEmailChange(email: String) = _uiState.update { it.copy(email = email, emailError = null) }
    fun onPasswordChange(pw: String) = _uiState.update { it.copy(password = pw, passwordError = null) }
    fun onConfirmPasswordChange(pw: String) = _uiState.update { it.copy(confirmPassword = pw, confirmPasswordError = null) }

    fun register() {
        val state = _uiState.value
        var hasError = false

        if (state.email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(state.email).matches()) {
            _uiState.update { it.copy(emailError = "Valid email required") }
            hasError = true
        }
        if (state.password.length < 8) {
            _uiState.update { it.copy(passwordError = "Password must be at least 8 characters") }
            hasError = true
        }
        if (state.password != state.confirmPassword) {
            _uiState.update { it.copy(confirmPasswordError = "Passwords do not match") }
            hasError = true
        }
        if (hasError) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val displayName = state.displayName.takeIf { it.isNotBlank() }
            when (val result = authRepository.register(state.email, state.password, displayName)) {
                is Result.Success -> _uiState.update { it.copy(isRegistered = true, isLoading = false) }
                is Result.Error -> _uiState.update { it.copy(error = result.message, isLoading = false) }
            }
        }
    }
}
