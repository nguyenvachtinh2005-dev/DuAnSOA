package com.soa.homecare.customer.feature.profile.ui

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soa.homecare.customer.core.ui.UiState
import com.soa.homecare.customer.feature.profile.data.model.UpdateProfileRequest
import com.soa.homecare.customer.feature.profile.data.model.UserProfileDto
import com.soa.homecare.customer.feature.profile.data.repository.ProfileRepository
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
                .onFailure { _profileState.value = UiState.Error(it.message ?: "Lỗi tải hồ sơ") }
        }
    }

    fun updateProfile(fullName: String, email: String, phone: String, avatarUrl: String?) {
        if (fullName.isBlank()) {
            _updateState.value = UiState.Error("Họ tên không được để trống")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            _updateState.value = UiState.Error("Định dạng email không hợp lệ")
            return
        }
        if (!phone.trim().matches(Regex("^0\\d{9}$"))) {
            _updateState.value = UiState.Error("Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0")
            return
        }

        viewModelScope.launch {
            _updateState.value = UiState.Loading
            val request = UpdateProfileRequest(
                fullName = fullName.trim(),
                email = email.trim(),
                phoneNumber = phone.trim(),
                avatarUrl = avatarUrl?.trim()?.ifBlank { null }
            )
            repository.updateProfile(request)
                .onSuccess { updated ->
                    _profileState.value = UiState.Success(updated)
                    _updateState.value = UiState.Success("Cập nhật thông tin cá nhân thành công")
                }
                .onFailure {
                    _updateState.value = UiState.Error(it.message ?: "Email hoặc số điện thoại đã được sử dụng")
                }
        }
    }
}