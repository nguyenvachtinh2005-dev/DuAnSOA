package com.soa.homecare.customer.feature.payment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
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
import com.soa.homecare.customer.core.ui.components.CustomerLayout
import com.soa.homecare.customer.core.ui.components.CustomerTab
import com.soa.homecare.customer.feature.activity.ActivityBookingItem
import com.soa.homecare.customer.feature.activity.confirmBookingPaymentOnXampp
import com.soa.homecare.customer.feature.activity.fetchActivityBookingsFromXampp
import com.soa.homecare.customer.feature.activity.fetchPaidBookingHistoryFromXampp
import com.soa.homecare.customer.feature.activity.paidBookingHistory
import com.soa.homecare.customer.feature.activity.resolveBookingIdFromXampp
import com.soa.homecare.customer.feature.booking.ServiceBookingDraft
import com.soa.homecare.customer.feature.booking.formatVnd
import kotlinx.coroutines.launch

private data class PendingPaymentTarget(
    val bookingId: Long?,
    val serviceName: String,
    val optionTitle: String,
    val recipientName: String,
    val address: String,
    val startDateTime: String,
    val estimatedCost: Long,
    val fromDraft: ServiceBookingDraft? = null
)

private fun List<ActivityBookingItem>.sortedNewestFirst(): List<ActivityBookingItem> =
    sortedByDescending { it.id.trim().toLongOrNull() ?: 0L }

private fun ServiceBookingDraft.resolveLocalBookingId(): Long? {
    val candidates = listOf(dispatchStatus, note, status)
    for (raw in candidates) {
        val text = raw.trim()
        if (text.isEmpty()) continue
        val match = Regex("""(?i)(?:booking[_\s-]?id|id|#)\s*[:=]?\s*(\d+)""").find(text)
        if (match != null) {
            return match.groupValues[1].toLongOrNull()
        }
        text.toLongOrNull()?.let { return it }
    }
    return null
}

private fun ServiceBookingDraft.toPendingTarget(): PendingPaymentTarget = PendingPaymentTarget(
    bookingId = resolveLocalBookingId(),
    serviceName = serviceName,
    optionTitle = optionTitle,
    recipientName = recipientName,
    address = address,
    startDateTime = startDateTime,
    estimatedCost = estimatedCost,
    fromDraft = this
)

private fun ActivityBookingItem.toPendingTarget(): PendingPaymentTarget = PendingPaymentTarget(
    bookingId = id.trim().toLongOrNull(),
    serviceName = serviceName,
    optionTitle = optionTitle,
    recipientName = recipientName,
    address = address,
    startDateTime = startDateTime,
    estimatedCost = estimatedCost,
    fromDraft = null
)

@Composable
fun PaymentScreen(
    booking: ServiceBookingDraft?,
    onPaymentCompleted: (ServiceBookingDraft) -> Unit,
    onTabSelected: (CustomerTab) -> Unit,
    onProfileClick: () -> Unit,
    onNavigateHome: () -> Unit,
    userId: Long = 1L,
    fallbackPaidItems: List<ActivityBookingItem> = emptyList()
) {
    val coroutineScope = rememberCoroutineScope()
    val methods = listOf("Tiền mặt", "Chuyển khoản", "Ví điện tử")
    var selectedMethod by remember { mutableStateOf(methods.first()) }
    var paymentStatusText by remember { mutableStateOf<String?>(null) }
    var isConfirmingPayment by remember { mutableStateOf(false) }

    var pendingBookings by remember { mutableStateOf<List<ActivityBookingItem>>(emptyList()) }
    var selectedTarget by remember { mutableStateOf(booking?.toPendingTarget()) }

    var paidHistory by remember { mutableStateOf(fallbackPaidItems.paidBookingHistory().sortedNewestFirst()) }
    var isLoadingHistory by remember { mutableStateOf(true) }
    var historyNotice by remember { mutableStateOf<String?>(null) }

    fun loadPaymentData() {
        coroutineScope.launch {
            isLoadingHistory = true
            historyNotice = null

            val allBookingsResult = fetchActivityBookingsFromXampp(userId = userId)
            allBookingsResult.onSuccess { allItems ->
                val unpaid = allItems
                    .filter { !it.isPaidForHistory }
                    .sortedNewestFirst()
                pendingBookings = unpaid

                val currentSelectedId = selectedTarget?.bookingId
                selectedTarget = when {
                    currentSelectedId != null && unpaid.any { it.id.toLongOrNull() == currentSelectedId } ->
                        selectedTarget
                    booking != null -> booking.toPendingTarget()
                    unpaid.isNotEmpty() -> unpaid.first().toPendingTarget()
                    else -> null
                }
            }

            val historyResult = fetchPaidBookingHistoryFromXampp(
                userId = userId,
                fallbackItems = paidHistory.ifEmpty { fallbackPaidItems }
            )
            historyResult
                .onSuccess { items ->
                    paidHistory = items.paidBookingHistory().sortedNewestFirst()
                }
                .onFailure { err ->
                    paidHistory = (paidHistory.ifEmpty { fallbackPaidItems })
                        .paidBookingHistory()
                        .sortedNewestFirst()
                    historyNotice = "Không tải được lịch sử thanh toán (${err.message ?: "lỗi mạng"})."
                }
            isLoadingHistory = false
        }
    }

    LaunchedEffect(booking) {
        if (booking != null) {
            selectedTarget = booking.toPendingTarget()
        }
    }

    LaunchedEffect(userId) {
        loadPaymentData()
    }

    CustomerLayout(
        currentTab = CustomerTab.PAYMENT,
        onBrandClick = onNavigateHome,
        onProfileClick = onProfileClick,
        onTabSelected = onTabSelected
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Lịch sử thanh toán",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { loadPaymentData() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Tải lại lịch sử"
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = "Quay lại trang chủ",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(26.dp)
                            .clickable { onNavigateHome() }
                    )
                }
            }

            if (isLoadingHistory) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (paymentStatusText != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = paymentStatusText.orEmpty(),
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            val activeTarget = selectedTarget
            if (activeTarget != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = activeTarget.bookingId?.let { "Xác nhận thanh toán đơn #$it" }
                                ?: "Xác nhận thanh toán đơn hiện tại",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Dịch vụ: ${activeTarget.serviceName}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Gói dịch vụ: ${activeTarget.optionTitle}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Người được chăm sóc: ${activeTarget.recipientName}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Địa chỉ: ${activeTarget.address}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Ngày & giờ bắt đầu: ${activeTarget.startDateTime}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Tổng tiền: ${formatVnd(activeTarget.estimatedCost)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            text = "Phương thức thanh toán",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            methods.forEach { method ->
                                FilterChip(
                                    selected = selectedMethod == method,
                                    onClick = { selectedMethod = method },
                                    label = { Text(method, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Button(
                            enabled = !isConfirmingPayment,
                            onClick = {
                                coroutineScope.launch {
                                    isConfirmingPayment = true
                                    val targetBookingId = activeTarget.bookingId
                                        ?: resolveBookingIdFromXampp(
                                            startDateTime = activeTarget.startDateTime,
                                            estimatedCost = activeTarget.estimatedCost,
                                            recipientName = activeTarget.recipientName,
                                            userId = userId
                                        )

                                    if (targetBookingId == null) {
                                        paymentStatusText = "Không tìm thấy đơn khớp. Hãy đặt lịch mới trước khi thanh toán."
                                        isConfirmingPayment = false
                                        return@launch
                                    }

                                    val result = confirmBookingPaymentOnXampp(
                                        bookingId = targetBookingId,
                                        paymentMethodLabel = selectedMethod,
                                        userId = userId
                                    )
                                    result
                                        .onSuccess {
                                            activeTarget.fromDraft?.let { draft ->
                                                onPaymentCompleted(
                                                    draft.copy(
                                                        status = "Đã xác nhận đơn",
                                                        paymentMethod = selectedMethod
                                                    )
                                                )
                                            }
                                            selectedTarget = null
                                            paymentStatusText = "Đã lưu thanh toán đơn #$targetBookingId (${formatVnd(activeTarget.estimatedCost)}) qua $selectedMethod."
                                            loadPaymentData()
                                        }
                                        .onFailure { err ->
                                            paymentStatusText = "Lỗi cập nhật thanh toán: ${err.message ?: "không xác định"}."
                                        }
                                    isConfirmingPayment = false
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text(if (isConfirmingPayment) "Đang lưu..." else "Xác nhận thanh toán")
                        }
                    }
                }
            }

            if (pendingBookings.isNotEmpty()) {
                Text(
                    text = "Đơn chờ thanh toán (${pendingBookings.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                pendingBookings.forEach { item ->
                    val isSelected = selectedTarget?.bookingId?.toString() == item.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedTarget = item.toPendingTarget() },
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${item.id} • ${item.serviceName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = item.paymentStatus,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                            Text(
                                text = "Người được chăm sóc: ${item.recipientName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Thời gian: ${item.startDateTime} • ${formatVnd(item.estimatedCost)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (!historyNotice.isNullOrBlank()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = historyNotice.orEmpty(),
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Text(
                text = "Đơn đã thanh toán (${paidHistory.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            when {
                isLoadingHistory && paidHistory.isEmpty() -> {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Đang tải lịch sử thanh toán...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                paidHistory.isEmpty() -> {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Chưa có đơn nào đã thanh toán.",
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    paidHistory.forEach { item ->
                        PaidHistoryCard(item = item)
                    }
                }
            }
        }
    }
}

@Composable
private fun PaidHistoryCard(item: ActivityBookingItem) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${item.id} • ${item.serviceName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = item.paymentStatus,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            if (item.optionTitle.isNotBlank()) {
                Text(
                    text = item.optionTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
                text = "Thời gian: ${item.startDateTime} • ${item.paymentMethod}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Số tiền: ${formatVnd(item.estimatedCost)} • ${item.stage.label}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}