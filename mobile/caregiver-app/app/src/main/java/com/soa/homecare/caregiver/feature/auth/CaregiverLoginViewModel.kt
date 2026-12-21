package com.soa.homecare.caregiver.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soa.homecare.caregiver.core.model.LoginRequest
import com.soa.homecare.caregiver.core.validation.InputValidators
import com.soa.homecare.caregiver.domain.repository.CaregiverAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CaregiverLoginViewModel(
    private val repository: CaregiverAuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaregiverLoginUiState())
    val uiState: StateFlow<CaregiverLoginUiState> = _uiState.asStateFlow()

    fun onIdentifierChange(value: String) {
        _uiState.update { it.copy(identifier = value, identifierError = null, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, errorMessage = null) }
    }

    fun onIdentifierFocusLost() {
        _uiState.update {
            it.copy(
                identifierError = InputValidators.EmailFieldValidator.validateOnFocusLost(
                    it.identifier,
                    required = true
                )
            )
        }
    }

    fun onPasswordFocusLost() {
        _uiState.update {
            it.copy(
                passwordError = InputValidators.PasswordFieldValidator.validateOnFocusLost(
                    it.password,
                    required = true
                )
            )
        }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun consumeLoginSuccess() {
        _uiState.update { it.copy(isLoginSuccess = false) }
    }

    fun submitLogin() {
        val current = _uiState.value
        val identifierError = InputValidators.EmailFieldValidator.validateOnSubmit(
            current.identifier,
            required = true
        )
        val passwordError = InputValidators.PasswordFieldValidator.validateOnSubmit(
            current.password,
            required = true
        )

        if (identifierError != null || passwordError != null) {
            _uiState.update {
                it.copy(
                    identifierError = identifierError,
                    passwordError = passwordError,
                    errorMessage = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.login(LoginRequest(current.identifier.trim(), current.password)).fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false, isLoginSuccess = true) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Đăng nhập thất bại."
                        )
                    }
                }
            )
        }
    }
}