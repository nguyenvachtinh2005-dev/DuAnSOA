package com.soa.homecare.customer.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soa.homecare.customer.core.model.LoginRequest
import com.soa.homecare.customer.core.validation.InputValidators.EmailFieldValidator
import com.soa.homecare.customer.core.validation.InputValidators.PasswordFieldValidator
import com.soa.homecare.customer.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onIdentifierChange(value: String) {
        _uiState.update {
            it.copy(
                identifier = value,
                emailError = null,
                errorMessage = null
            )
        }
    }

    fun onIdentifierFocusLost() {
        _uiState.update { current ->
            current.copy(
                emailError = EmailFieldValidator.validateOnFocusLost(current.identifier, required = false)
            )
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                passwordError = null,
                errorMessage = null
            )
        }
    }

    fun onPasswordFocusLost() {
        _uiState.update { current ->
            current.copy(
                passwordError = PasswordFieldValidator.validateOnFocusLost(current.password, required = false)
            )
        }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onConsumeLoginSuccess() {
        _uiState.update { it.copy(isLoginSuccess = false) }
    }

    fun onLoginClick() {
        val current = _uiState.value
        val cleanIdentifier = current.identifier.trim()

        val emailError = EmailFieldValidator.validateOnSubmit(cleanIdentifier, required = true)
        val passwordError = PasswordFieldValidator.validateOnSubmit(current.password, required = true)

        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(
                    emailError = emailError,
                    passwordError = passwordError,
                    errorMessage = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    emailError = null,
                    passwordError = null,
                    errorMessage = null
                )
            }
            val result = authRepository.login(
                LoginRequest(
                    identifier = cleanIdentifier,
                    password = current.password
                )
            )
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoginSuccess = true
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = throwable.message ?: "Không thể kết nối tới hệ thống, vui lòng thử lại."
                        )
                    }
                }
            )
        }
    }
}