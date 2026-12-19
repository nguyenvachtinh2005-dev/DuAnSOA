package com.soa.homecare.caregiver.feature.shifts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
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
import com.soa.homecare.caregiver.data.remote.CaregiverAssignment
import com.soa.homecare.caregiver.data.remote.CaregiverAssignmentApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShiftsState(
    val assignments: UiState<List<CaregiverAssignment>> = UiState.Loading,
    val processingId: Long? = null,
    val feedback: String? = null,
    val error: String? = null
)

class CaregiverShiftsViewModel(private val api: CaregiverAssignmentApi) : ViewModel() {
    private val _state = MutableStateFlow(ShiftsState())
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        if (_state.value.processingId != null) return
        _state.value = ShiftsState()
        viewModelScope.launch {
            _state.value = ShiftsState(assignments = gatewayCall { api.list() }.requireData().fold(
                { UiState.Success(it) },
                { UiState.Error(it.message ?: "Không thể tải ca chăm sóc.") }
            ))
        }
    }

    fun respond(id: Long, accept: Boolean) {
        val current = _state.value
        val assignments = (current.assignments as? UiState.Success)?.data ?: return
        if (current.processingId != null) return
        _state.update { it.copy(processingId = id, feedback = null, error = null) }
        viewModelScope.launch {
            gatewayCall { if (accept) api.accept(id) else api.reject(id) }.requireData().fold(
                onSuccess = { saved ->
                    _state.value = ShiftsState(
                        assignments = UiState.Success(assignments.map { if (it.id == saved.id) saved else it }),
                        feedback = if (accept) "Đã nhận ca." else "Đã từ chối ca."
                    )
                },
                onFailure = { error ->
                    _state.update { it.copy(processingId = null, error = error.message ?: "Không thể phản hồi lời mời.") }
                }
            )
        }
    }
}

internal fun CaregiverAssignment.isActiveShift() =
    assignmentStatus == "ACCEPTED" && bookingStatus == "IN_PROGRESS"

internal fun CaregiverAssignment.isInvitation() =
    assignmentStatus == "ASSIGNED" && bookingStatus == "PENDING"

@Composable
fun CaregiverShiftsScreen(state: ShiftsState, vm: CaregiverShiftsViewModel, activeOnly: Boolean) {
    when (val result = state.assignments) {
        UiState.Idle, UiState.Loading -> LoadingBox()
        is UiState.Error -> ErrorBannerView(result.message, onRetry = vm::load)
        is UiState.Success -> {
            val invitations = if (activeOnly) emptyList() else result.data.filter { it.isInvitation() }
            val accepted = result.data.filter {
                if (activeOnly) it.isActiveShift() else it.assignmentStatus == "ACCEPTED"
            }.sortedBy { it.scheduledStart }
            LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    if (!activeOnly) Text("Lời mời chăm sóc", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = vm::load, enabled = state.processingId == null) { Text("Làm mới") }
                    if (!activeOnly && invitations.isEmpty()) Text("Bạn chưa có lời mời chờ phản hồi.")
                    state.feedback?.let { Text(it) }
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
                items(invitations, key = { it.id }) { shift ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            ShiftDetails(shift)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { vm.respond(shift.id, true) }, enabled = state.processingId == null) {
                                    Text(if (state.processingId == shift.id) "Đang xử lý…" else "Nhận ca")
                                }
                                TextButton(onClick = { vm.respond(shift.id, false) }, enabled = state.processingId == null) {
                                    Text("Từ chối")
                                }
                            }
                        }
                    }
                }
                item {
                    if (accepted.isEmpty()) Text(if (activeOnly) "Không có ca đang thực hiện." else "Chưa có đơn đã nhận.")
                }
                items(accepted, key = { it.id }) { shift ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            ShiftDetails(shift)
                            Text(shift.bookingStatus)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShiftDetails(shift: CaregiverAssignment) {
    Text(shift.serviceName ?: "Ca chăm sóc", style = MaterialTheme.typography.titleMedium)
    Text("${shift.scheduledStart.replace('T', ' ').take(16)} – ${shift.scheduledEnd.replace('T', ' ').take(16)}")
    shift.note?.takeIf { it.isNotBlank() }?.let { Text(it) }
}
