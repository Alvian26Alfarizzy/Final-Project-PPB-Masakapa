package com.masakapa.app.ui.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masakapa.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val fullNameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onFullNameChange(value: String) {
        _uiState.update { it.copy(fullName = value, fullNameError = null, generalError = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, generalError = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, generalError = null) }
    }

    fun clearErrors() {
        _uiState.update {
            it.copy(
                fullNameError = null,
                emailError = null,
                passwordError = null,
                generalError = null
            )
        }
    }

    private fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()
    }

    fun login(onSuccess: () -> Unit) {
        val state = _uiState.value
        val emailErr = when {
            state.email.isBlank() -> "Email wajib diisi"
            !isValidEmail(state.email) -> "Format email tidak valid"
            else -> null
        }
        val passwordErr = when {
            state.password.isBlank() -> "Kata sandi wajib diisi"
            state.password.length < 8 -> "Kata sandi minimal 8 karakter"
            else -> null
        }

        if (emailErr != null || passwordErr != null) {
            _uiState.update { it.copy(emailError = emailErr, passwordError = passwordErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            val result = authRepository.login(state.email, state.password)
            _uiState.update { it.copy(isLoading = false) }
            result.onSuccess {
                onSuccess()
            }.onFailure { err ->
                _uiState.update { it.copy(generalError = err.message ?: "Gagal masuk ke akun") }
            }
        }
    }

    fun register(onSuccess: () -> Unit) {
        val state = _uiState.value
        val nameErr = if (state.fullName.trim().length < 2) "Nama lengkap minimal 2 karakter" else null
        val emailErr = when {
            state.email.isBlank() -> "Email wajib diisi"
            !isValidEmail(state.email) -> "Format email tidak valid"
            else -> null
        }
        val passwordErr = when {
            state.password.isBlank() -> "Kata sandi wajib diisi"
            state.password.length < 8 -> "Kata sandi minimal 8 karakter"
            else -> null
        }

        if (nameErr != null || emailErr != null || passwordErr != null) {
            _uiState.update {
                it.copy(
                    fullNameError = nameErr,
                    emailError = emailErr,
                    passwordError = passwordErr
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            val result = authRepository.register(state.fullName, state.email, state.password)
            _uiState.update { it.copy(isLoading = false) }
            result.onSuccess {
                onSuccess()
            }.onFailure { err ->
                _uiState.update { it.copy(generalError = err.message ?: "Gagal membuat akun") }
            }
        }
    }

    fun continueWithGoogle(onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            val result = authRepository.loginWithGoogleDemo()
            _uiState.update { it.copy(isLoading = false) }
            result.onSuccess {
                onSuccess()
            }.onFailure { err ->
                _uiState.update { it.copy(generalError = err.message ?: "Autentikasi gagal") }
            }
        }
    }

    fun logout() {
        authRepository.logout()
        _uiState.value = AuthUiState()
    }
}
