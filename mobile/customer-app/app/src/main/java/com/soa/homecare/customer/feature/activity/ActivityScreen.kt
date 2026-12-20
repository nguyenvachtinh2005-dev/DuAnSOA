package com.soa.homecare.customer.feature.activity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soa.homecare.customer.core.ui.components.CustomerFooter
import com.soa.homecare.customer.core.ui.components.CustomerTab
import com.soa.homecare.customer.feature.booking.formatVnd
import kotlinx.coroutines.launch

private fun List<ActivityBookingItem>.sortedNewestFirst(): List<ActivityBookingItem> =
    sortedByDescending { it.id.toLongOrNull() ?: 0L }

@Composable
fun ActivityScreen(
    items: List<ActivityBookingItem>,
    onTabSelected: (CustomerTab) -> Unit,
    onPayItem: (ActivityBookingItem) -> Unit,
    onCreateNewBooking: () -> Unit,
    onNavigateBack: () -> Unit,
    userId: Long = 1L,
    onRemoteItemsSynced: (List<ActivityBookingItem>) -> Unit = {},
    onOpenBookingMessages: (String) -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    val sortedInitial = remember(items) { items.sortedNewestFirst() }

    var selectedFilter by remember { mutableStateOf(ActivityFilter.ALL) }
    var hasSyncedRemote by remember { mutableStateOf(false) }
    var uiState by remember {
        mutableStateOf<ActivityUiState>(
            if (sortedInitial.isEmpty()) {
                ActivityUiState.Loading
            } else {
                ActivityUiState.Success(items = sortedInitial)
            }
        )
    }

    fun syncFromXampp(showBlockingLoading: Boolean = false) {
        coroutineScope.launch {
            val currentList = when (val state = uiState) {
                is ActivityUiState.Success -> state.items
                is ActivityUiState.Error -> state.cachedItems.ifEmpty { sortedInitial }
                ActivityUiState.Loading -> sortedInitial
            }

            uiState = if (showBlockingLoading && currentList.isEmpty()) {
                ActivityUiState.Loading
            } else {
                ActivityUiState.Success(
                    items = currentList,
                    selectedFilter = selectedFilter,
                    isSyncingRemote = true,
                    syncNotice = null
                )
            }

            val result = fetchActivityBookingsFromXampp(
                userId = userId,
                fallbackItems = currentList
            )

            result
                .onSuccess { syncedItems ->
                    val ordered = syncedItems.sortedNewestFirst()
                    hasSyncedRemote = true
                    onRemoteItemsSynced(ordered)
                    uiState = ActivityUiState.Success(
                        items = ordered,
                        selectedFilter = selectedFilter,
                        isSyncingRemote = false,
                        syncNotice = null
                    )
                }
                .onFailure { err ->
                    val fallback = currentList.ifEmpty { sortedInitial }.sortedNewestFirst()
                    uiState = if (fallback.isNotEmpty()) {
                        ActivityUiState.Success(
                            items = fallback,
                            selectedFilter = selectedFilter,
                            isSyncingRemote = false,
                            syncNotice = "Không đồng bộ được XAMPP (${err.message ?: "lỗi mạng"}), đang hiển thị dữ liệu hiện tại."
                        )
                    } else {
                        ActivityUiState.Error(
                            message = err.message ?: "Không tải được danh sách hoạt động từ XAMPP.",
                            cachedItems = fallback
                        )
                    }
                }
        }
    }

    LaunchedEffect(userId) {
        hasSyncedRemote = false
        syncFromXampp(showBlockingLoading = sortedInitial.isEmpty())
    }

    LaunchedEffect(sortedInitial) {
        if (hasSyncedRemote || sortedInitial.isEmpty()) return@LaunchedEffect
        val state = uiState
        if (state is ActivityUiState.Success && !state.isSyncingRemote) {
            uiState = state.copy(items = sortedInitial)
        } else if (state is ActivityUiState.Loading) {
            uiState = ActivityUiState.Success(items = sortedInitial, selectedFilter = selectedFilter)
        }
    }

    val activeSourceItems = when (val state = uiState) {
        is ActivityUiState.Success -> state.items
        is ActivityUiState.Error -> state.cachedItems
        ActivityUiState.Loading -> sortedInitial
    }

    val filteredItems = remember(activeSourceItems, selectedFilter) {
        val filterStage = selectedFilter.stage
        if (filterStage == null) {
            activeSourceItems
        } else {
            activeSourceItems.filter { it.stage == filterStage }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            CustomerFooter(
                currentTab = CustomerTab.ACTIVITY,
                onTabSelected = onTabSelected
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hoạt động",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { syncFromXampp(showBlockingLoading = false) }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Đồng bộ XAMPP"
                        )
                    }
                    Button(
                        onClick = onCreateNewBooking,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Đặt lịch mới",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Đặt lịch mới")
                    }
                }
            }

            if ((uiState as? ActivityUiState.Success)?.isSyncingRemote == true) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActivityFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = {
                            selectedFilter = filter
                            val current = uiState
                            if (current is ActivityUiState.Success) {
                                uiState = current.copy(selectedFilter = filter)
                            }
                        },
                        label = {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            val notice = (uiState as? ActivityUiState.Success)?.syncNotice
            if (!notice.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = notice,
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            when (val state = uiState) {
                ActivityUiState.Loading -> {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Đang tải trạng thái đơn từ XAMPP...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                is ActivityUiState.Error -> {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Button(onClick = { syncFromXampp(showBlockingLoading = true) }) {
                                Text("Thử lại")
                            }
                        }
                    }
                }

                is ActivityUiState.Success -> {
                    if (filteredItems.isEmpty()) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Chưa có hoạt động nào trong mục \"${selectedFilter.label}\".",
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        filteredItems.forEach { item ->
                            ActivityItemCard(
                                item = item,
                                onPayClick = { onPayItem(item) },
                                onSupportClick = { onOpenBookingMessages(item.id) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Quay lại",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Quay lại")
            }
        }
    }
}

@Composable
private fun ActivityItemCard(
    item: ActivityBookingItem,
    onPayClick: () -> Unit,
    onSupportClick: () -> Unit
) {
    val canPay = item.stage == BookingLifecycleStage.BEFORE_BOOKING && !item.isPaidForHistory

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = canPay) {
                if (canPay) onPayClick()
            },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (canPay) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${item.id} • ${item.serviceName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (canPay) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Text(
                        text = "${item.stage.stepIndex}/5 • ${item.stage.label}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (canPay) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )
                }
            }

            LifecycleStepBar(currentStep = item.stage.stepIndex)

            Text(
                text = item.optionTitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Người được chăm sóc: ${item.recipientName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!item.caregiverName.isNullOrBlank()) {
                Text(
                    text = "Người chăm sóc: ${item.caregiverName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Thời gian: ${item.startDateTime} • ${item.timeSlot}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Địa chỉ: ${item.address}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (item.note.isNotBlank()) {
                Text(
                    text = "Ghi chú: ${item.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (item.isPaidForHistory) "Đã thanh toán" else "Chi phí dự kiến",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatVnd(item.estimatedCost),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSupportClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = "Hỗ trợ đơn",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hỗ trợ đơn")
                }

                if (canPay) {
                    Button(
                        onClick = onPayClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Payments,
                            contentDescription = "Thanh toán",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Thanh toán")
                    }
                }
            }
        }
    }
}

@Composable
private fun LifecycleStepBar(currentStep: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (step in 1..5) {
            val active = step <= currentStep
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp),
                shape = RoundedCornerShape(999.dp),
                color = if (active) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ) {}
        }
    }
}