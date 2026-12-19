package com.soa.homecare.caregiver.feature.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.soa.homecare.caregiver.core.ui.components.AppScreenScaffold
import com.soa.homecare.caregiver.core.ui.components.ErrorBannerView
import com.soa.homecare.caregiver.core.ui.components.LoadingBox
import com.soa.homecare.caregiver.data.remote.CaregiverNotification
import com.soa.homecare.caregiver.data.remote.CaregiverNotificationApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val PAGE_SIZE = 30

data class NotificationState(
    val items: UiState<List<CaregiverNotification>> = UiState.Loading,
    val canLoadMore: Boolean = false,
    val loadingMore: Boolean = false,
    val nextPage: Int = 1,
    val pageError: String? = null
)

class CaregiverNotificationsViewModel(private val api: CaregiverNotificationApi) : ViewModel() {
    private val _state = MutableStateFlow(NotificationState())
    val state = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        if (_state.value.loadingMore) return
        _state.value = NotificationState()
        fetch(1, emptyList())
    }

    fun loadMore() {
        val previous = _state.value
        if (!previous.canLoadMore || previous.loadingMore) return
        val items = (previous.items as? UiState.Success)?.data.orEmpty()
        _state.update { it.copy(loadingMore = true, pageError = null) }
        fetch(previous.nextPage, items)
    }

    private fun fetch(pageNumber: Int, previous: List<CaregiverNotification>) {
        viewModelScope.launch {
            gatewayCall { api.list(PAGE_SIZE, pageNumber) }.requireData().fold(
                onSuccess = { page ->
                    _state.value = NotificationState(
                        items = UiState.Success((previous + page).distinctBy { it.id }),
                        nextPage = pageNumber + 1,
                        canLoadMore = page.size == PAGE_SIZE
                    )
                },
                onFailure = { error ->
                    val message = error.message ?: "Không thể tải thông báo."
                    _state.update {
                        if (pageNumber == 1) NotificationState(items = UiState.Error(message))
                        else it.copy(loadingMore = false, pageError = message)
                    }
                }
            )
        }
    }
}

@Composable
fun CaregiverNotificationsScreen(
    state: NotificationState,
    vm: CaregiverNotificationsViewModel,
    onBack: () -> Unit
) {
    AppScreenScaffold("Thông báo", canNavigateBack = true, onNavigateBack = onBack) {
        when (val result = state.items) {
            UiState.Idle, UiState.Loading -> LoadingBox()
            is UiState.Error -> ErrorBannerView(result.message, onRetry = vm::refresh)
            is UiState.Success -> LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    TextButton(onClick = vm::refresh, enabled = !state.loadingMore) { Text("Làm mới") }
                    if (result.data.isEmpty()) Text("Bạn chưa có thông báo về ca chăm sóc.")
                }
                items(result.data, key = { it.id }) { item ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(item.message)
                            Text(item.createdAt.replace('T', ' ').take(16), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (state.canLoadMore) {
                    item {
                        state.pageError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        TextButton(onClick = vm::loadMore, enabled = !state.loadingMore) {
                            Text(if (state.loadingMore) "Đang tải…" else "Xem thêm")
                        }
                    }
                }
            }
        }
    }
}
