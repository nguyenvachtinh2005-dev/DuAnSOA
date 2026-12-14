package com.soa.homecare.customer.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import java.text.NumberFormat
import java.util.Locale

data class ServiceBookingDraft(
    val serviceName: String,
    val optionTitle: String,
    val timeSlot: String,
    val recipientName: String,
    val address: String,
    val startDateTime: String,
    val note: String,
    val estimatedCost: Long,
    val status: String = "Chờ thanh toán"
)

private data class ServiceOptionItem(
    val title: String,
    val detail: String,
    val basePrice: Long
)

fun formatVnd(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    return "${formatter.format(amount)}đ"
}

private fun getOptionsForService(serviceName: String): List<ServiceOptionItem> {
    return when {
        serviceName.contains("cao tuổi", ignoreCase = true) -> listOf(
            ServiceOptionItem("Chăm sóc theo ca (4h)", "Hỗ trợ sinh hoạt, ăn uống, nhắc uống thuốc, trò chuyện", 280_000L),
            ServiceOptionItem("Chăm sóc theo ngày (8h)", "Theo dõi sức khỏe, vệ sinh cá nhân, vận động nhẹ", 520_000L),
            ServiceOptionItem("Chăm sóc dài hạn / theo tuần", "Lịch cố định có điều phối viên theo dõi sát", 3_200_000L)
        )
        serviceName.contains("điều dưỡng", ignoreCase = true) -> listOf(
            ServiceOptionItem("Thay băng & chăm sóc vết thương", "Thực hiện vô khuẩn tại nhà theo chỉ định", 220_000L),
            ServiceOptionItem("Theo dõi dấu hiệu sinh tồn & tiêm", "Huyết áp, đường huyết, tiêm thuốc theo y lệnh", 200_000L),
            ServiceOptionItem("Chăm sóc ống thông / đặt sonde", "Kiểm tra, vệ sinh và hướng dẫn người nhà", 300_000L)
        )
        serviceName.contains("vật lý trị liệu", ignoreCase = true) -> listOf(
            ServiceOptionItem("Phục hồi vận động cơ - khớp", "Xoa bóp trị liệu, kéo giãn, giảm đau cứng khớp", 320_000L),
            ServiceOptionItem("Tập đi & thăng bằng tại nhà", "Hỗ trợ tập đứng, bước đi, phòng tránh té ngã", 340_000L),
            ServiceOptionItem("Phục hồi sau tai biến / chấn thương", "Bài tập chuyên biệt theo từng giai đoạn", 380_000L)
        )
        serviceName.contains("sau mổ", ignoreCase = true) -> listOf(
            ServiceOptionItem("Chăm sóc vết mổ & dẫn lưu", "Kiểm tra dịch, thay băng, ngừa nhiễm trùng", 250_000L),
            ServiceOptionItem("Hỗ trợ vận động sớm sau phẫu thuật", "Trở mình, ngồi dậy, tập thở nhẹ an toàn", 290_000L),
            ServiceOptionItem("Theo dõi dinh dưỡng & hồi phục", "Ghi chép tình trạng hằng ngày cho gia đình", 310_000L)
        )
        serviceName.contains("mẹ và bé", ignoreCase = true) -> listOf(
            ServiceOptionItem("Chăm sóc mẹ sau sinh tại nhà", "Hỗ trợ hồi phục, massage thư giãn, gọi sữa", 350_000L),
            ServiceOptionItem("Tắm bé & massage sơ sinh", "Tắm ấm chuẩn an toàn, chăm sóc rốn và da bé", 240_000L),
            ServiceOptionItem("Gói combo mẹ & bé theo buổi", "Chăm sóc đồng thời cả mẹ và bé trong 1 buổi", 520_000L)
        )
        else -> listOf(
            ServiceOptionItem("Gói cơ bản theo buổi", "Nhân sự đến hỗ trợ trực tiếp tại nhà", 250_000L),
            ServiceOptionItem("Gói nâng cao theo lịch", "Linh hoạt sắp xếp thời gian theo nhu cầu", 450_000L)
        )
    }
}

@Composable
fun ServiceDetailScreen(
    category: ServiceCategory,
    onBookedSuccess: (ServiceBookingDraft) -> Unit,
    onNavigateToPayment: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val options = remember(category.name) { getOptionsForService(category.name) }
    val timeSlots = listOf("Buổi sáng (08:00)", "Buổi chiều (14:00)", "Buổi tối (18:30)")

    var selectedOption by remember(category.name) { mutableStateOf(options.first()) }
    var selectedSlot by remember { mutableStateOf(timeSlots.first()) }
    var recipientName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var startDateTime by remember { mutableStateOf("2026-12-15 08:00") }
    var note by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var createdDraft by remember { mutableStateOf<ServiceBookingDraft?>(null) }

    val estimatedCost = remember(selectedOption, selectedSlot) {
        val surcharge = if (selectedSlot.contains("tối", ignoreCase = true)) 30_000L else 0L
        selectedOption.basePrice + surcharge
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = category.name,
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
                        .clickable { onNavigateBack() }
                )
            }

            if (category.subtitle.isNotBlank()) {
                Text(
                    text = category.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Chọn gói / hạng mục dịch vụ",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            options.forEach { option ->
                val isSelected = option.title == selectedOption.title
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedOption = option
                            createdDraft = null
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                text = formatVnd(option.basePrice),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                        Text(
                            text = option.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            Text(
                text = "Khung giờ mong muốn",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                timeSlots.forEach { slot ->
                    FilterChip(
                        selected = selectedSlot == slot,
                        onClick = {
                            selectedSlot = slot
                            createdDraft = null
                        },
                        label = {
                            Text(
                                text = slot,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            OutlinedTextField(
                value = recipientName,
                onValueChange = {
                    recipientName = it
                    errorMessage = null
                },
                label = { Text("Người được chăm sóc *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = address,
                onValueChange = {
                    address = it
                    errorMessage = null
                },
                label = { Text("Địa chỉ thực hiện dịch vụ *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = startDateTime,
                onValueChange = {
                    startDateTime = it
                    errorMessage = null
                },
                label = { Text("Ngày & giờ bắt đầu *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Ghi chú / yêu cầu đặc biệt cho ${category.name}") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chi phí dự kiến",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatVnd(estimatedCost),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            if (createdDraft != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Đã tạo lịch đặt cho ${createdDraft?.recipientName} (${createdDraft?.serviceName}). Vui lòng sang mục Thanh toán để hoàn tất.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Button(
                            onClick = onNavigateToPayment,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = "Thanh toán",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Thanh toán")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = {
                    when {
                        recipientName.isBlank() -> {
                            errorMessage = "Vui lòng nhập tên người được chăm sóc"
                            createdDraft = null
                        }
                        address.isBlank() -> {
                            errorMessage = "Vui lòng nhập địa chỉ thực hiện dịch vụ"
                            createdDraft = null
                        }
                        startDateTime.isBlank() -> {
                            errorMessage = "Vui lòng nhập ngày và giờ bắt đầu"
                            createdDraft = null
                        }
                        else -> {
                            errorMessage = null
                            val draft = ServiceBookingDraft(
                                serviceName = category.name,
                                optionTitle = selectedOption.title,
                                timeSlot = selectedSlot,
                                recipientName = recipientName.trim(),
                                address = address.trim(),
                                startDateTime = startDateTime.trim(),
                                note = note.trim(),
                                estimatedCost = estimatedCost,
                                status = "Chờ thanh toán"
                            )
                            createdDraft = draft
                            onBookedSuccess(draft)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Đặt lịch")
            }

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