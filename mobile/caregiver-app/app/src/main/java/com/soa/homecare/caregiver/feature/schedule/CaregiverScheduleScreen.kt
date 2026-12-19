package com.soa.homecare.caregiver.feature.schedule

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import com.soa.homecare.caregiver.core.ui.components.ErrorBannerView
import com.soa.homecare.caregiver.core.ui.components.LoadingBox
import com.soa.homecare.caregiver.data.remote.CaregiverScheduleApi
import com.soa.homecare.caregiver.data.remote.ScheduleRequest
import com.soa.homecare.caregiver.data.remote.WorkSchedule
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScheduleState(
    val schedules: UiState<List<WorkSchedule>> = UiState.Loading,
    val draft: WorkSchedule? = null,
    val saving: Boolean = false,
    val error: String? = null
)

class CaregiverScheduleViewModel(private val api: CaregiverScheduleApi) : ViewModel() {
    private val _state = MutableStateFlow(ScheduleState())
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.value = ScheduleState()
        viewModelScope.launch {
            _state.value = ScheduleState(schedules = gatewayCall { api.list() }.requireData().fold(
                { UiState.Success(it) },
                { UiState.Error(it.message ?: "Không thể tải lịch làm việc.") }
            ))
        }
    }

    fun edit(draft: WorkSchedule?) {
        _state.update { if (it.saving) it else it.copy(draft = draft, error = null) }
    }

    fun save() {
        val current = _state.value
        val draft = current.draft ?: return
        val schedules = (current.schedules as? UiState.Success)?.data ?: return
        if (current.saving) return
        val date = runCatching { LocalDate.parse(draft.date.trim()) }.getOrNull()
        val start = parseTime(draft.start)
        val end = parseTime(draft.end)
        if (date == null || start == null || end == null || end <= start) {
            _state.update { it.copy(error = "Nhập ngày YYYY-MM-DD và giờ HH:mm hoặc HH:mm:ss. Giờ kết thúc phải sau giờ bắt đầu.") }
            return
        }
        val request = ScheduleRequest(date.toString(), start.toString(), end.toString(), draft.status,
            draft.note?.trim()?.ifEmpty { null })
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            gatewayCall {
                if (draft.id == 0L) api.create(request) else api.update(draft.id, request)
            }.requireData().fold(
                onSuccess = { saved ->
                    val updated = (schedules.filterNot { it.id == saved.id } + saved)
                        .sortedWith(compareBy(WorkSchedule::date, WorkSchedule::start))
                    _state.value = ScheduleState(schedules = UiState.Success(updated))
                },
                onFailure = { error ->
                    _state.update { it.copy(saving = false, error = error.message ?: "Không thể lưu lịch.") }
                }
            )
        }
    }

    private fun parseTime(value: String): LocalTime? {
        val time = value.trim()
        if (!Regex("\\d{2}:\\d{2}(:\\d{2})?").matches(time)) return null
        return runCatching { LocalTime.parse(time) }.getOrNull()
    }
}

@Composable
fun CaregiverScheduleScreen(state: ScheduleState, vm: CaregiverScheduleViewModel) {
    BackHandler(enabled = state.saving) {}
    when (val result = state.schedules) {
        UiState.Idle, UiState.Loading -> LoadingBox()
        is UiState.Error -> ErrorBannerView(result.message, onRetry = vm::load)
        is UiState.Success -> Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val draft = state.draft
            if (draft == null) {
                Button(onClick = { vm.edit(WorkSchedule(0, LocalDate.now().toString(), "", "", "AVAILABLE", null)) }) {
                    Text("Đăng ký ca làm việc")
                }
                if (result.data.isEmpty()) Text("Bạn chưa có lịch làm việc.")
                result.data.forEach { schedule ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(schedule.date, style = MaterialTheme.typography.titleMedium)
                            Text("${schedule.start} – ${schedule.end}")
                            Text(when (schedule.status) {
                                "AVAILABLE" -> "Sẵn sàng"
                                "UNAVAILABLE" -> "Tạm ngừng"
                                else -> schedule.status
                            })
                            schedule.note?.let { Text(it) }
                            TextButton(onClick = { vm.edit(schedule) }) { Text("Sửa lịch") }
                        }
                    }
                }
            } else {
                val enabled = !state.saving
                ScheduleField("Ngày (YYYY-MM-DD)", draft.date, enabled) { vm.edit(draft.copy(date = it)) }
                ScheduleField("Bắt đầu (HH:mm)", draft.start, enabled) { vm.edit(draft.copy(start = it)) }
                ScheduleField("Kết thúc (HH:mm)", draft.end, enabled) { vm.edit(draft.copy(end = it)) }
                Text("Khả năng nhận ca", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = draft.status == "AVAILABLE",
                        enabled = enabled,
                        onClick = { vm.edit(draft.copy(status = "AVAILABLE")) },
                        label = { Text("Sẵn sàng") }
                    )
                    FilterChip(
                        selected = draft.status == "UNAVAILABLE",
                        enabled = enabled,
                        onClick = { vm.edit(draft.copy(status = "UNAVAILABLE")) },
                        label = { Text("Tạm ngừng") }
                    )
                }
                ScheduleField("Ghi chú", draft.note.orEmpty(), enabled) { vm.edit(draft.copy(note = it)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = vm::save, enabled = enabled) { Text(if (enabled) "Lưu" else "Đang lưu…") }
                    TextButton(onClick = { vm.edit(null) }, enabled = enabled) { Text("Hủy") }
                }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@Composable
private fun ScheduleField(label: String, value: String, enabled: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(value, onChange, label = { Text(label) }, enabled = enabled,
        modifier = Modifier.fillMaxWidth(), singleLine = true)
}
