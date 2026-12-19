package com.soa.homecare.caregiver.feature.account

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soa.homecare.caregiver.core.network.gatewayCall
import com.soa.homecare.caregiver.core.ui.UiState
import com.soa.homecare.caregiver.core.ui.components.ErrorBannerView
import com.soa.homecare.caregiver.core.ui.components.LoadingBox
import com.soa.homecare.caregiver.data.remote.PersonalInfo
import com.soa.homecare.caregiver.data.remote.PersonalInfoApi
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PersonalInfoState(
    val profile: UiState<PersonalInfo?> = UiState.Loading
)

class PersonalInfoViewModel(private val api: PersonalInfoApi) : ViewModel() {
    private val _state = MutableStateFlow(PersonalInfoState())
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.value = PersonalInfoState()
        viewModelScope.launch {
            _state.value = gatewayCall { api.load() }.fold(
                onSuccess = { PersonalInfoState(profile = UiState.Success(it)) },
                onFailure = { PersonalInfoState(profile = UiState.Error(it.message ?: "Không thể tải thông tin.")) }
            )
        }
    }

}

private val genders = mapOf("MALE" to "Nam", "FEMALE" to "Nữ", "OTHER" to "Khác")
private val serviceZone = ZoneId.of("Asia/Ho_Chi_Minh")

private fun calendarDate(date: String?): String? {
    if (date == null || 'T' !in date) return date
    return runCatching { Instant.parse(date).atZone(serviceZone).toLocalDate().toString() }
        .getOrDefault(date)
}

@Composable
fun PersonalInfoScreen(state: PersonalInfoState, vm: PersonalInfoViewModel) {
    when (val result = state.profile) {
        UiState.Idle, UiState.Loading -> LoadingBox()
        is UiState.Error -> ErrorBannerView(result.message, onRetry = vm::load)
        is UiState.Success -> {
            val profile = result.data
            if (profile == null) Text("Bạn chưa bổ sung thông tin cá nhân.")
            else {
                PersonalValue("Họ và tên", profile.fullName)
                PersonalValue("Số điện thoại", profile.phone)
                PersonalValue("Ngày sinh", calendarDate(profile.dateOfBirth))
                PersonalValue("Giới tính", genders[profile.gender])
                PersonalValue("Đường dẫn ảnh đại diện", profile.avatarUrl)
            }
        }
    }
}

@Composable
private fun PersonalValue(label: String, value: String?) {
    Text(label, style = MaterialTheme.typography.labelLarge)
    Text(value?.takeIf { it.isNotBlank() } ?: "Chưa cung cấp")
}
