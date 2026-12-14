package com.soa.homecare.customer.feature.payment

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soa.homecare.customer.core.ui.components.CustomerLayout
import com.soa.homecare.customer.core.ui.components.CustomerTab
import com.soa.homecare.customer.feature.booking.ServiceBookingDraft
import com.soa.homecare.customer.feature.booking.formatVnd

@Composable
fun PaymentScreen(
    booking: ServiceBookingDraft?,
    onPaymentCompleted: (ServiceBookingDraft) -> Unit,
    onTabSelected: (CustomerTab) -> Unit,
    onProfileClick: () -> Unit,
    onNavigateHome: () -> Unit
) {
    val methods = listOf("Tiền mặt", "Chuyển khoản", "Ví điện tử")
    var selectedMethod by remember { mutableStateOf(methods.first()) }
    var paymentStatusText by remember { mutableStateOf<String?>(null) }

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
                    text = "Thanh toán dịch vụ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Quay lại trang chủ",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(26.dp)
                        .clickable { onNavigateHome() }
                )
            }

            if (booking == null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Chưa có lịch đặt nào chờ thanh toán. Hãy chọn dịch vụ và bấm Đặt lịch trước.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onNavigateHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Về trang chủ")
                }
            } else {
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
                            text = "Dịch vụ: ${booking.serviceName}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Gói dịch vụ: ${booking.optionTitle}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Khung giờ: ${booking.timeSlot}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Người được chăm sóc: ${booking.recipientName}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Địa chỉ: ${booking.address}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Ngày & giờ bắt đầu: ${booking.startDateTime}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (booking.note.isNotBlank()) {
                            Text(
                                text = "Ghi chú: ${booking.note}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            text = "Trạng thái: ${booking.status}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tổng tiền cần thanh toán: ${formatVnd(booking.estimatedCost)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Text(
                    text = "Phương thức thanh toán",
                    style = MaterialTheme.typography.titleSmall,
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

                Button(
                    onClick = {
                        onPaymentCompleted(booking.copy(status = "Đã thanh toán ($selectedMethod)"))
                        paymentStatusText = "Thanh toán thành công ${formatVnd(booking.estimatedCost)} qua $selectedMethod."
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Thanh toán")
                }
            }
        }
    }
}