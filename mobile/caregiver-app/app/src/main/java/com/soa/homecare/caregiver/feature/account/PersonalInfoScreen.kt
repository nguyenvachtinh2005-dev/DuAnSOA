package com.soa.homecare.caregiver.feature.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soa.homecare.caregiver.core.network.gatewayCall
import com.soa.homecare.caregiver.core.network.requireData
import com.soa.homecare.caregiver.core.ui.UiState
import com.soa.homecare.caregiver.core.ui.components.AppScreenScaffold
import com.soa.homecare.caregiver.core.ui.components.ErrorBannerView
import com.soa.homecare.caregiver.core.ui.components.LoadingBox
import com.soa.homecare.caregiver.data.remote.PersonalInfo
import com.soa.homecare.caregiver.data.remote.PersonalInfoApi
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PersonalInfoState(
    val profile: UiState<PersonalInfo?> = UiState.Loading,
    val draft: PersonalInfo? = null,
    val saving: Boolean = false,
    val error: String? = null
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

    fun edit() {
        val profile = (_state.value.profile as? UiState.Success)?.data
        _state.update {
            val draft = profile?.copy(dateOfBirth = calendarDate(profile.dateOfBirth))
                ?: PersonalInfo(null, null, null, null, null)
            it.copy(draft = draft, error = null)
        }
    }

    fun change(draft: PersonalInfo?) {
        _state.update { if (it.saving) it else it.copy(draft = draft, error = null) }
    }

    fun save() {
        val current = _state.value
        val draft = current.draft ?: return
        if (current.saving) return
        val name = draft.fullName.orEmpty().trim()
        val date = draft.dateOfBirth?.trim()?.ifEmpty { null }
        val error = when {
            name.length < 2 -> "Họ và tên phải có ít nhất 2 ký tự."
            date != null && runCatching { LocalDate.parse(date) }.isFailure -> "Ngày sinh phải có dạng YYYY-MM-DD."
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(error = error) }
            return
        }

        val request = draft.copy(
            fullName = name,
            phone = draft.phone?.trim()?.ifEmpty { null },
            dateOfBirth = date,
            avatarUrl = draft.avatarUrl?.trim()?.ifEmpty { null }
        )
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            gatewayCall { api.update(request) }.requireData().fold(
                onSuccess = { _state.value = PersonalInfoState(profile = UiState.Success(it)) },
                onFailure = { error ->
                    _state.update { it.copy(saving = false, error = error.message ?: "Không thể lưu thông tin.") }
                }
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
fun PersonalInfoScreen(state: PersonalInfoState, vm: PersonalInfoViewModel, onBack: () -> Unit) {
    BackHandler(enabled = state.saving) {}
    AppScreenScaffold("Thông tin cá nhân", canNavigateBack = !state.saving, onNavigateBack = onBack) {
        when (val result = state.profile) {
            UiState.Idle, UiState.Loading -> LoadingBox()
            is UiState.Error -> ErrorBannerView(result.message, onRetry = vm::load)
            is UiState.Success -> Column(
                modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val draft = state.draft
                val profile = result.data
                if (draft != null) {
                    PersonalField("Họ và tên", draft.fullName, !state.saving) { vm.change(draft.copy(fullName = it)) }
                    PersonalField("Số điện thoại", draft.phone, !state.saving) { vm.change(draft.copy(phone = it)) }
                    PersonalField("Ngày sinh (YYYY-MM-DD)", draft.dateOfBirth, !state.saving) {
                        vm.change(draft.copy(dateOfBirth = it))
                    }
                    Text("Giới tính", style = MaterialTheme.typography.labelLarge)
                    genders.forEach { (code, label) ->
                        FilterChip(
                            selected = draft.gender == code,
                            onClick = { vm.change(draft.copy(gender = code.takeUnless { it == draft.gender })) },
                            enabled = !state.saving,
                            label = { Text(label) }
                        )
                    }
                    PersonalField("Đường dẫn ảnh đại diện", draft.avatarUrl, !state.saving) {
                        vm.change(draft.copy(avatarUrl = it))
                    }
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = vm::save, enabled = !state.saving) {
                        Text(if (state.saving) "Đang lưu…" else "Lưu")
                    }
                    TextButton(onClick = { vm.change(null) }, enabled = !state.saving) { Text("Hủy sửa") }
                } else {
                    if (profile == null) Text("Bạn chưa bổ sung thông tin cá nhân.")
                    else {
                        PersonalValue("Họ và tên", profile.fullName)
                        PersonalValue("Số điện thoại", profile.phone)
                        PersonalValue("Ngày sinh", calendarDate(profile.dateOfBirth))
                        PersonalValue("Giới tính", genders[profile.gender])
                        PersonalValue("Đường dẫn ảnh đại diện", profile.avatarUrl)
                    }
                    Button(onClick = vm::edit) { Text(if (profile == null) "Bổ sung thông tin" else "Sửa thông tin") }
                }
            }
        }
    }
}

@Composable
private fun PersonalField(label: String, value: String?, enabled: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value.orEmpty(), onValueChange = onChange, label = { Text(label) },
        enabled = enabled, singleLine = true, modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun PersonalValue(label: String, value: String?) {
    Text(label, style = MaterialTheme.typography.labelLarge)
    Text(value?.takeIf { it.isNotBlank() } ?: "Chưa cung cấp")
}
