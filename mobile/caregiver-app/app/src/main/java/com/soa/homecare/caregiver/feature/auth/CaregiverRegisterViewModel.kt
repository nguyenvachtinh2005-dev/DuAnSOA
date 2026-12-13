package com.soa.homecare.caregiver.feature.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soa.homecare.caregiver.core.model.RegisterCaregiverRequest
import com.soa.homecare.caregiver.domain.repository.CaregiverAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CaregiverRegisterViewModel(private val repository: CaregiverAuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CaregiverRegisterUiState())
    val uiState = _uiState.asStateFlow()

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, errorMessage = null) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, errorMessage = null) }
    fun onConfirmPasswordChange(value: String) = _uiState.update {
        it.copy(confirmPassword = value, errorMessage = null)
    }
    fun togglePasswordVisibility() = _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    fun toggleConfirmPasswordVisibility() = _uiState.update {
        it.copy(isConfirmPasswordVisible = !it.isConfirmPasswordVisible)
    }

    fun onLocalNetworkPermissionDenied() {
        _uiState.update { it.copy(errorMessage = "Hãy cho phép Caregiver truy cập mạng nội bộ để đăng ký.") }
    }

    fun validate(): Boolean {
        val state = _uiState.value
        if (state.isLoading || state.accountStatus != null) return false
        val error = when {
            !Patterns.EMAIL_ADDRESS.matcher(state.email.trim()).matches() -> "Email không hợp lệ."
            state.password.length < 8 -> "Mật khẩu phải có ít nhất 8 ký tự."
            state.password != state.confirmPassword -> "Mật khẩu xác nhận không khớp."
            else -> null
        }
        _uiState.update { it.copy(errorMessage = error) }
        return error == null
    }

    fun submitRegister() {
        if (!validate()) return
        val state = _uiState.value
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            repository.registerCaregiver(RegisterCaregiverRequest(state.email.trim(), state.password)).fold(
                onSuccess = { status ->
                    _uiState.value = CaregiverRegisterUiState(accountStatus = status)
                },
                onFailure = { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.message ?: "Đăng ký thất bại.") }
                }
            )
        }
    }
}
