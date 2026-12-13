package com.soa.homecare.caregiver.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soa.homecare.caregiver.core.model.CaregiverProfile
import com.soa.homecare.caregiver.core.model.CaregiverProfileRequest
import com.soa.homecare.caregiver.core.ui.UiState
import com.soa.homecare.caregiver.data.repository.CaregiverProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CaregiverProfileForm(
    val introduction: String = "",
    val qualification: String = "",
    val experienceYears: String = "0",
    val licenseNumber: String = ""
)

data class CaregiverProfileUiState(
    val profile: UiState<CaregiverProfile?> = UiState.Loading,
    val form: CaregiverProfileForm? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null
)

class CaregiverProfileViewModel(
    private val repository: CaregiverProfileRepository
) : ViewModel() {
    private val _state = MutableStateFlow(CaregiverProfileUiState())
    val state = _state.asStateFlow()

    init {
        load()
    }

    fun retryLoad() {
        if (_state.value.profile is UiState.Error) load()
    }

    private fun load() {
        _state.value = CaregiverProfileUiState()
        viewModelScope.launch {
            repository.load().fold(
                onSuccess = { profile ->
                    _state.value = CaregiverProfileUiState(
                        profile = UiState.Success(profile),
                        form = if (profile == null) CaregiverProfileForm() else null
                    )
                },
                onFailure = {
                    _state.value = CaregiverProfileUiState(
                        profile = UiState.Error(it.message ?: "Không thể tải hồ sơ.")
                    )
                }
            )
        }
    }

    fun edit() {
        val profile = (_state.value.profile as? UiState.Success)?.data ?: return
        _state.update {
            it.copy(
                form = CaregiverProfileForm(
                    introduction = profile.introduction.orEmpty(),
                    qualification = profile.qualification.orEmpty(),
                    experienceYears = profile.experienceYears.toString(),
                    licenseNumber = profile.licenseNumber.orEmpty()
                )
            )
        }
    }

    fun changeForm(form: CaregiverProfileForm) {
        _state.update { if (it.isSaving) it else it.copy(form = form, saveError = null) }
    }

    fun cancelEdit() {
        _state.update { if (it.isSaving) it else it.copy(form = null, saveError = null) }
    }

    fun save() {
        val current = _state.value
        val loaded = current.profile as? UiState.Success ?: return
        val form = current.form ?: return
        if (current.isSaving) return

        val years = form.experienceYears.trim().toLongOrNull()
        if (years == null || years !in 0L..4_294_967_295L) {
            _state.update { it.copy(saveError = "Số năm kinh nghiệm phải là số nguyên từ 0 đến 4294967295.") }
            return
        }

        val request = CaregiverProfileRequest(
            introduction = form.introduction.trim().ifEmpty { null },
            qualification = form.qualification.trim().ifEmpty { null },
            experienceYears = years,
            licenseNumber = form.licenseNumber.trim().ifEmpty { null }
        )
        _state.update { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            repository.save(loaded.data?.id, request).fold(
                onSuccess = { profile ->
                    _state.value = CaregiverProfileUiState(profile = UiState.Success(profile))
                },
                onFailure = { error ->
                    _state.update { it.copy(isSaving = false, saveError = error.message ?: "Không thể lưu hồ sơ.") }
                }
            )
        }
    }
}
