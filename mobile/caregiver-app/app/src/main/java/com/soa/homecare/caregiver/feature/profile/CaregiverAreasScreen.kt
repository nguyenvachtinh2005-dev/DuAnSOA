package com.soa.homecare.caregiver.feature.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import com.soa.homecare.caregiver.core.ui.components.EmptyStateView
import com.soa.homecare.caregiver.core.ui.components.ErrorBannerView
import com.soa.homecare.caregiver.core.ui.components.LoadingBox
import com.soa.homecare.caregiver.data.remote.AreaRequest
import com.soa.homecare.caregiver.data.remote.CaregiverArea
import com.soa.homecare.caregiver.data.remote.CaregiverAreaApi
import com.soa.homecare.caregiver.data.repository.CaregiverProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AreaState(
    val areas: UiState<List<CaregiverArea>?> = UiState.Loading,
    val draft: CaregiverArea? = null,
    val toDelete: CaregiverArea? = null,
    val busy: Boolean = false,
    val error: String? = null
)

class CaregiverAreasViewModel(
    private val api: CaregiverAreaApi,
    private val profiles: CaregiverProfileRepository
) : ViewModel() {
    private var profileId: Long? = null
    private val _state = MutableStateFlow(AreaState())
    val state = _state.asStateFlow()

    init { load() }

    fun refreshIfMissingProfile() {
        if (_state.value.areas == UiState.Success(null)) load()
    }

    fun load() {
        _state.value = AreaState()
        viewModelScope.launch {
            val result = profiles.load().fold(
                onSuccess = { profile ->
                    profileId = profile?.id
                    if (profile == null) Result.success(null)
                    else gatewayCall { api.list(profile.id) }.requireData()
                },
                onFailure = { Result.failure(it) }
            )
            _state.value = AreaState(areas = result.fold(
                { UiState.Success(it) },
                { UiState.Error(it.message ?: "Không thể tải khu vực hoạt động.") }
            ))
        }
    }

    fun edit(area: CaregiverArea?) = _state.update {
        if (it.busy) it else it.copy(draft = area, error = null)
    }

    fun confirmDelete(area: CaregiverArea?) = _state.update {
        if (it.busy) it else it.copy(toDelete = area, error = null)
    }

    fun save() {
        val owner = profileId ?: return
        val area = _state.value.draft ?: return
        val province = area.province.trim()
        if (province.isEmpty()) {
            _state.update { it.copy(error = "Vui lòng nhập tỉnh/thành phố.") }
            return
        }
        val request = AreaRequest(province, area.district?.trim()?.ifEmpty { null })
        mutate {
            gatewayCall {
                if (area.id == 0L) api.add(owner, request) else api.update(area.id, request)
            }.requireData().map { saved ->
                if (area.id == 0L) it + saved else it.map { row -> if (row.id == saved.id) saved else row }
            }
        }
    }

    fun delete() {
        val area = _state.value.toDelete ?: return
        mutate { items ->
            gatewayCall { api.delete(area.id) }.requireData().mapCatching { deletion ->
                check(deletion.deleted && deletion.id == area.id) { "Máy chủ chưa xác nhận xóa khu vực." }
                items.filterNot { it.id == area.id }
            }
        }
    }

    private fun mutate(call: suspend (List<CaregiverArea>) -> Result<List<CaregiverArea>>) {
        val current = _state.value
        val items = (current.areas as? UiState.Success)?.data ?: return
        if (current.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            call(items).fold(
                onSuccess = { _state.value = AreaState(areas = UiState.Success(it)) },
                onFailure = { error ->
                    _state.update { it.copy(busy = false, toDelete = null, error = error.message ?: "Thao tác thất bại.") }
                }
            )
        }
    }
}

@Composable
fun CaregiverAreasScreen(state: AreaState, vm: CaregiverAreasViewModel, onProfile: () -> Unit, onBack: () -> Unit) {
    BackHandler(enabled = state.busy) {}
    AppScreenScaffold("Khu vực hoạt động", canNavigateBack = !state.busy, onNavigateBack = onBack) {
        when (val result = state.areas) {
            UiState.Idle, UiState.Loading -> LoadingBox()
            is UiState.Error -> ErrorBannerView(result.message, onRetry = vm::load)
            is UiState.Success -> {
                val areas = result.data
                if (areas == null) {
                    EmptyStateView("Chưa có hồ sơ chuyên môn", "Tạo hồ sơ để quản lý khu vực.", actionLabel = "Hồ sơ của tôi", onActionClick = onProfile)
                } else Column(
                    Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val draft = state.draft
                    if (draft != null) {
                        OutlinedTextField(draft.province, { vm.edit(draft.copy(province = it)) },
                            label = { Text("Tỉnh/thành phố") }, enabled = !state.busy, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(draft.district.orEmpty(), { vm.edit(draft.copy(district = it)) },
                            label = { Text("Quận/huyện (tùy chọn)") }, enabled = !state.busy, modifier = Modifier.fillMaxWidth())
                        Row {
                            Button(onClick = vm::save, enabled = !state.busy) { Text("Lưu") }
                            TextButton(onClick = { vm.edit(null) }, enabled = !state.busy) { Text("Hủy") }
                        }
                    } else {
                        Button(onClick = { vm.edit(CaregiverArea(0, "", null)) }, enabled = !state.busy) { Text("Th?m khu v?c") }
                        if (areas.isEmpty()) Text("Chưa có khu vực hoạt động.")
                        areas.forEach { area ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(area.province, style = MaterialTheme.typography.titleMedium)
                                    area.district?.let { Text(it) }
                                    Row {
                                        TextButton(onClick = { vm.edit(area) }, enabled = !state.busy) { Text("Sửa") }
                                        TextButton(onClick = { vm.confirmDelete(area) }, enabled = !state.busy) { Text("Xóa") }
                                    }
                                }
                            }
                        }
                    }
                    if (state.busy) Text("Đang xử lý…")
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
    state.toDelete?.let { area ->
        AlertDialog(
            onDismissRequest = { vm.confirmDelete(null) },
            title = { Text("Xóa khu vực hoạt động?") },
            text = { Text(listOfNotNull(area.province, area.district).joinToString(", ")) },
            confirmButton = { TextButton(onClick = vm::delete, enabled = !state.busy) { Text("Xóa") } },
            dismissButton = { TextButton(onClick = { vm.confirmDelete(null) }, enabled = !state.busy) { Text("Hủy") } }
        )
    }
}
