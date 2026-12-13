package com.soa.homecare.customer.feature.booking.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.soa.homecare.customer.core.ui.UiState
import com.soa.homecare.customer.core.ui.components.AppScreenScaffold
import com.soa.homecare.customer.core.ui.components.ErrorBannerView
import com.soa.homecare.customer.feature.booking.data.model.CareServiceDto
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private data class CareShiftOption(
    val label: String,
    val startHour: Int,
    val durationHours: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBookingScreen(
    viewModel: BookingViewModel,
    onBookingCreated: (String) -> Unit
) {
    val context = LocalContext.current
    val servicesState by viewModel.servicesState.collectAsState()
    val estimateState by viewModel.estimateState.collectAsState()
    val createBookingState by viewModel.createBookingState.collectAsState()

    var selectedService by remember { mutableStateOf<CareServiceDto?>(null) }
    var serviceMenuExpanded by remember { mutableStateOf(false) }
    var isRecurring by remember { mutableStateOf(false) }
    var patientName by remember { mutableStateOf("") }
    var patientPhone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    // Chế độ thời lượng theo FR-02: Theo giờ hoặc Theo ca
    var isShiftMode by remember { mutableStateOf(false) }
    var durationHours by remember { mutableIntStateOf(3) }
    val shiftOptions = remember {
        listOf(
            CareShiftOption("Ca sáng (07:00-10:00)", 7, 3),
            CareShiftOption("Ca trưa (10:00-13:00)", 10, 3),
            CareShiftOption("Ca chiều (13:00-18:00)", 13, 5),
            CareShiftOption("Ca tối (18:00-22:00)", 18, 4)
        )
    }
    var selectedShift by remember { mutableStateOf(shiftOptions[0]) }
    var specialNotes by remember { mutableStateOf("") }

    var startDateTime by remember { mutableStateOf(LocalDateTime.now().plusHours(4)) }
    val displayFormatter = remember { DateTimeFormatter.ofPattern("HH:mm - dd/MM/yyyy") }

    LaunchedEffect(createBookingState) {
        if (createBookingState is UiState.Success) {
            onBookingCreated((createBookingState as UiState.Success).data.bookingId)
        }
    }

    AppScreenScaffold(title = "Đặt lịch chăm sóc tại nhà") { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (createBookingState is UiState.Error) {
                ErrorBannerView(message = (createBookingState as UiState.Error).message)
            }

            // 1. Chọn 1 trong 7 loại hình dịch vụ chăm sóc (FR-02)
            val services = (servicesState as? UiState.Success)?.data ?: emptyList()
            ExposedDropdownMenuBox(
                expanded = serviceMenuExpanded,
                onExpandedChange = { serviceMenuExpanded = !serviceMenuExpanded }
            ) {
                OutlinedTextField(
                    value = selectedService?.name ?: "Chọn loại dịch vụ chăm sóc *",
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = serviceMenuExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = serviceMenuExpanded,
                    onDismissRequest = { serviceMenuExpanded = false }
                ) {
                    services.forEach { service ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = "${service.name} (${service.pricePerHour.toInt()}đ/giờ)",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = service.description,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            },
                            onClick = {
                                selectedService = service
                                serviceMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // Hiển thị mô tả chi tiết dịch vụ đang chọn (UC04 / FR-02)
            selectedService?.let { srv ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Nội dung chăm sóc (${srv.pricePerHour.toInt()} VNĐ/giờ):",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = srv.description,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // 2. Loại đặt lịch (UC05 - Bước 3: Một lần hoặc Định kỳ)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = !isRecurring, onClick = { isRecurring = false })
                Text("Đặt một lần")
                Spacer(modifier = Modifier.width(16.dp))
                RadioButton(selected = isRecurring, onClick = { isRecurring = true })
                Text("Đặt định kỳ")
            }

            // 3. Thông tin người được chăm sóc & địa chỉ (FR-05)
            OutlinedTextField(
                value = patientName,
                onValueChange = { patientName = it },
                label = { Text("Họ tên người được chăm sóc *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = patientPhone,
                onValueChange = { patientPhone = it },
                label = { Text("SĐT người được chăm sóc *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Địa chỉ thực hiện dịch vụ *") },
                modifier = Modifier.fillMaxWidth()
            )

            // 4. Chọn ngày & giờ bắt đầu (UC05 - tối thiểu trước 3 giờ)
            OutlinedButton(
                onClick = {
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            if (isShiftMode) {
                                startDateTime = LocalDateTime.of(year, month + 1, day, selectedShift.startHour, 0)
                            } else {
                                TimePickerDialog(
                                    context,
                                    { _, hour, minute ->
                                        startDateTime = LocalDateTime.of(year, month + 1, day, hour, minute)
                                    },
                                    startDateTime.hour,
                                    startDateTime.minute,
                                    true
                                ).show()
                            }
                        },
                        startDateTime.year,
                        startDateTime.monthValue - 1,
                        startDateTime.dayOfMonth
                    ).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Thời gian bắt đầu: ${startDateTime.format(displayFormatter)}")
            }

            // 5. Chọn thời lượng Theo giờ hoặc Theo ca (FR-02)
            Text("Hình thức thời lượng (FR-02):", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isShiftMode,
                    onClick = { isShiftMode = false },
                    label = { Text("Theo giờ") }
                )
                FilterChip(
                    selected = isShiftMode,
                    onClick = {
                        isShiftMode = true
                        durationHours = selectedShift.durationHours
                        startDateTime = startDateTime.withHour(selectedShift.startHour).withMinute(0)
                    },
                    label = { Text("Theo ca") }
                )
            }

            if (!isShiftMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 6, 9).forEach { hours ->
                        FilterChip(
                            selected = durationHours == hours,
                            onClick = { durationHours = hours },
                            label = { Text("$hours giờ") }
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    shiftOptions.forEach { shift ->
                        FilterChip(
                            selected = selectedShift == shift,
                            onClick = {
                                selectedShift = shift
                                durationHours = shift.durationHours
                                startDateTime = startDateTime.withHour(shift.startHour).withMinute(0)
                            },
                            label = { Text("${shift.label} - ${shift.durationHours} giờ") }
                        )
                    }
                }
            }

            // 6. Yêu cầu đặc biệt
            val finalNotes = if (isShiftMode) {
                "[${selectedShift.label}] $specialNotes".trim()
            } else {
                specialNotes
            }
            OutlinedTextField(
                value = specialNotes,
                onValueChange = { specialNotes = it },
                label = { Text("Yêu cầu đặc biệt (tùy chọn)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            // 7. Xem chi phí dự kiến (UC05 - Bước 5)
            OutlinedButton(
                onClick = {
                    viewModel.calculateEstimate(
                        serviceId = selectedService?.id.orEmpty(),
                        address = address,
                        durationHours = durationHours
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Xem chi phí dự kiến")
            }

            if (estimateState is UiState.Success) {
                val est = (estimateState as UiState.Success).data
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Giá dịch vụ ($durationHours giờ): ${est.basePrice.toInt()} VNĐ")
                        Text("Phụ phí khu vực: ${est.travelSurcharge.toInt()} VNĐ")
                        HorizontalDivider()
                        Text(
                            "Tổng chi phí dự kiến: ${est.totalEstimatedPrice.toInt()} VNĐ",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            } else if (estimateState is UiState.Error) {
                ErrorBannerView(message = (estimateState as UiState.Error).message)
            }

            // 8. Xác nhận đặt lịch
            Button(
                onClick = {
                    viewModel.createBooking(
                        serviceId = selectedService?.id.orEmpty(),
                        isRecurring = isRecurring,
                        patientName = patientName,
                        patientPhone = patientPhone,
                        address = address,
                        startDateTime = startDateTime,
                        durationHours = durationHours,
                        specialNotes = finalNotes
                    )
                },
                enabled = createBookingState !is UiState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (createBookingState is UiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Xác nhận đặt lịch")
                }
            }
        }
    }
}