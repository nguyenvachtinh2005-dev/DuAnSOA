package com.soa.homecare.customer.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soa.homecare.customer.core.model.UpdateProfileRequest
import com.soa.homecare.customer.core.model.UserProfileDto
import com.soa.homecare.customer.core.ui.UiState
import com.soa.homecare.customer.core.validation.InputValidators
import com.soa.homecare.customer.data.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProfileViewModel(private val repository: ProfileRepository) : ViewModel() {

    private val _profileState = MutableStateFlow<UiState<UserProfileDto>>(UiState.Idle)
    val profileState: StateFlow<UiState<UserProfileDto>> = _profileState.asStateFlow()

    private val _updateState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val updateState: StateFlow<UiState<String>> = _updateState.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        viewModelScope.launch {
            _profileState.value = UiState.Loading
            repository.getMyProfile()
                .onSuccess { _profileState.value = UiState.Success(it) }
                .onFailure { _profileState.value = UiState.Error(it.message ?: "Lỗi tải hồ sơ.") }
        }
    }

    fun updateProfile(fullName: String, email: String, phone: String, avatarUrl: String?) {
        val trimmedName = fullName.trim()
        if (trimmedName.isEmpty()) {
            _updateState.value = UiState.Error("Họ tên không được để trống.")
            return
        }
        InputValidators.EmailFieldValidator.validateOnSubmit(email, required = true)?.let {
            _updateState.value = UiState.Error(it)
            return
        }
        InputValidators.PhoneFieldValidator.validateOnSubmit(phone, required = true)?.let {
            _updateState.value = UiState.Error(it)
            return
        }

        viewModelScope.launch {
            _updateState.value = UiState.Loading
            val request = UpdateProfileRequest(
                fullName = trimmedName,
                email = email.trim(),
                phoneNumber = InputValidators.PhoneFieldValidator.filterDigitsOnly(phone.trim()),
                avatarUrl = avatarUrl?.trim()?.ifBlank { null }
            )
            repository.updateProfile(request)
                .onSuccess { updated ->
                    _profileState.value = UiState.Success(updated)
                    _updateState.value = UiState.Success("Cập nhật thông tin cá nhân thành công.")
                }
                .onFailure {
                    _updateState.value = UiState.Error(it.message ?: "Cập nhật thông tin cá nhân thất bại.")
                }
        }
    }
}