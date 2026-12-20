package com.soa.homecare.customer.feature.booking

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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.soa.homecare.customer.feature.dashboard.ServiceCategory
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DIACRITICS_RANGE = Regex("[\u0300-\u036f]+")
private val DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

private fun String.normalizedCaregiverKey(): String = Normalizer
    .normalize(this, Normalizer.Form.NFD)
    .replace(DIACRITICS_RANGE, "")
    .replace('đ', 'd')
    .replace('Đ', 'D')
    .lowercase()
    .trim()

private fun matchesCaregiverForService(caregiver: CaregiverOption, categoryName: String): Boolean {
    val cat = categoryName.normalizedCaregiverKey()
    if (cat.isBlank()) return true

    val combined = "${caregiver.specialty.orEmpty()} ${caregiver.fullName}".normalizedCaregiverKey()

    val keywords = when {
        cat.contains("cao " + "tuoi") -> listOf("cao " + "tuoi", "le thu " + "ha")
        cat.contains("vat ly") || cat.contains("ph" + "cn") || cat.contains("phuc " + "hoi") ->
            listOf("vat ly", "ph" + "cn", "phuc " + "hoi", "tran minh " + "khoa", "dang quoc " + "bao")
        cat.contains("hoi " + "suc") || cat.contains("cap " + "cuu") ->
            listOf("hoi " + "suc", "cap " + "cuu", "pham ngoc " + "mai")
        cat.contains("dieu " + "duong") ->
            listOf("dieu " + "duong", "tran truong " + "thach")
        else -> listOf(cat)
    }
    return keywords.any { combined.contains(it) }
}

private fun filterCaregiversStrictlyForService(
    categoryName: String,
    caregivers: List<CaregiverOption>
): List<CaregiverOption> {
    val suggested = suggestedCaregiversForService(categoryName, caregivers)
    val strict = suggested.filter { matchesCaregiverForService(it, categoryName) }
    return strict.ifEmpty { suggested }
}

private fun parseStartDateTimeOrDefault(raw: String): LocalDateTime {
    val trimmed = raw.trim()
    val normalized = trimmed.replace('T', ' ')
    val candidates = listOf(
        DATE_TIME_FORMATTER,
        DateTimeFormatter.ofPattern("yyyy-MM-dd H:mm", Locale.US),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)
    )
    for (fmt in candidates) {
        runCatching { return LocalDateTime.parse(normalized, fmt) }
    }
    return LocalDateTime.of(2026, 12, 15, 8, 0)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceBookingScreen(
    category: ServiceCategory,
    onBookedSuccess: (ServiceBookingDraft) -> Unit,
    onNavigateToPayment: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val options = remember(category.name) { getOptionsForService(category.name) }
    val timeSlots = listOf("Buổi sáng (08:00)", "Buổi chiều (14:00)", "Buổi tối (18:30)")

    val savedRecipients = RecipientDirectoryStore.recipients
    val availableCaregivers = CaregiverDirectoryStore.caregivers
    val serviceCaregivers = remember(category.name, availableCaregivers.size) {
        filterCaregiversStrictlyForService(category.name, availableCaregivers.toList())
    }

    LaunchedEffect(Unit) {
        fetchRecipientsSafe()
        fetchCaregiversSafe()
    }

    var selectedOption by remember(category.name) { mutableStateOf(options.first()) }
    var selectedSlot by remember { mutableStateOf(timeSlots.first()) }

    var useNewRecipient by remember { mutableStateOf(false) }
    var recipientDropdownExpanded by remember { mutableStateOf(false) }
    var selectedRecipient by remember { mutableStateOf(savedRecipients.firstOrNull()) }
    var newRecipientName by remember { mutableStateOf("") }

    var address by remember { mutableStateOf("") }
    var startDateTime by remember { mutableStateOf("2026-12-15 08:00") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var pendingPickedDate by remember { mutableStateOf(LocalDate.of(2026, 12, 15)) }
    var note by remember { mutableStateOf("") }

    var selectedCaregiver by remember(category.name) { mutableStateOf<CaregiverOption?>(null) }
    var caregiverQuery by remember(category.name) { mutableStateOf("") }
    var caregiverDropdownExpanded by remember { mutableStateOf(false) }
    val caregiverSearchFocus = remember { FocusRequester() }

    val filteredCaregivers = remember(serviceCaregivers, caregiverQuery) {
        val q = caregiverQuery.normalizedCaregiverKey()
        if (q.isBlank()) {
            serviceCaregivers
        } else {
            serviceCaregivers.filter { option ->
                option.fullName.normalizedCaregiverKey().contains(q)
            }
        }
    }

    var selectedPaymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var createdDraft by remember { mutableStateOf<ServiceBookingDraft?>(null) }

    LaunchedEffect(savedRecipients.size) {
        if (selectedRecipient == null && savedRecipients.isNotEmpty()) {
            selectedRecipient = savedRecipients.first()
        }
    }

    LaunchedEffect(caregiverDropdownExpanded) {
        if (caregiverDropdownExpanded) {
            caregiverSearchFocus.requestFocus()
        }
    }

    if (showDatePicker) {
        val initialDate = parseStartDateTimeOrDefault(startDateTime).toLocalDate()
        val initialMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            pendingPickedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        showDatePicker = false
                        showTimePicker = true
                    }
                ) {
                    Text("Tiếp")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Hủy")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val initialTime = parseStartDateTimeOrDefault(startDateTime).toLocalTime()
        val timePickerState = rememberTimePickerState(
            initialHour = initialTime.hour,
            initialMinute = initialTime.minute,
            is24Hour = true
        )

        Dialog(onDismissRequest = { showTimePicker = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Chọn giờ chăm sóc",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    TimePicker(state = timePickerState)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showTimePicker = false }) {
                            Text("Hủy")
                        }
                        TextButton(
                            onClick = {
                                val pickedTime = LocalTime.of(
                                    timePickerState.hour,
                                    timePickerState.minute
                                )
                                startDateTime = LocalDateTime.of(pendingPickedDate, pickedTime)
                                    .format(DATE_TIME_FORMATTER)
                                errorMessage = null
                                createdDraft = null
                                showTimePicker = false
                            }
                        ) {
                            Text("Xác nhận")
                        }
                    }
                }
            }
        }
    }

    val effectiveRecipientName = if (useNewRecipient) {
        newRecipientName.trim()
    } else {
        selectedRecipient?.fullName.orEmpty()
    }

    val trimmedCaregiverQuery = caregiverQuery.trim()
    val effectiveCaregiverOption: CaregiverOption? = when {
        selectedCaregiver != null -> selectedCaregiver
        trimmedCaregiverQuery.isNotEmpty() &&
                !trimmedCaregiverQuery.equals("Tự động ghép người chăm sóc phù hợp", ignoreCase = true) -> {
            CaregiverOption(
                id = "custom-${trimmedCaregiverQuery.normalizedCaregiverKey().replace(' ', '-')}",
                fullName = trimmedCaregiverQuery,
                phone = null,
                specialty = category.name,
                isCustom = true
            )
        }
        else -> null
    }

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

            Text(
                text = "Người được chăm sóc *",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !useNewRecipient,
                    onClick = {
                        useNewRecipient = false
                        errorMessage = null
                    },
                    label = { Text("Có sẵn") }
                )
                FilterChip(
                    selected = useNewRecipient,
                    onClick = {
                        useNewRecipient = true
                        errorMessage = null
                    },
                    label = { Text("Người mới") }
                )
            }

            if (!useNewRecipient) {
                ExposedDropdownMenuBox(
                    expanded = recipientDropdownExpanded,
                    onExpandedChange = { recipientDropdownExpanded = !recipientDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedRecipient?.fullName.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        placeholder = { Text("Chưa có người có sẵn, bấm Người mới để thêm") },
                        label = { Text("Chọn từ danh sách có sẵn") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = recipientDropdownExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = recipientDropdownExpanded,
                        onDismissRequest = { recipientDropdownExpanded = false }
                    ) {
                        if (savedRecipients.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Danh sách trống — chuyển sang Người mới") },
                                onClick = {
                                    useNewRecipient = true
                                    recipientDropdownExpanded = false
                                }
                            )
                        } else {
                            savedRecipients.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text(item.fullName, fontWeight = FontWeight.Medium) },
                                    onClick = {
                                        selectedRecipient = item
                                        errorMessage = null
                                        recipientDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = newRecipientName,
                    onValueChange = {
                        newRecipientName = it
                        errorMessage = null
                    },
                    label = { Text("Nhập tên người được chăm sóc mới *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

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
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Chọn ngày & giờ chăm sóc"
                        )
                    }
                },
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

            Text(
                text = "Người chăm sóc",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            ExposedDropdownMenuBox(
                expanded = caregiverDropdownExpanded,
                onExpandedChange = { caregiverDropdownExpanded = !caregiverDropdownExpanded }
            ) {
                OutlinedTextField(
                    value = selectedCaregiver?.fullName
                        ?: trimmedCaregiverQuery.ifBlank { "Tự động ghép người chăm sóc phù hợp" },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Chọn hoặc tìm người chăm sóc") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = caregiverDropdownExpanded)
                    },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = caregiverDropdownExpanded,
                    onDismissRequest = { caregiverDropdownExpanded = false }
                ) {
                    OutlinedTextField(
                        value = caregiverQuery,
                        onValueChange = { query ->
                            caregiverQuery = query
                            selectedCaregiver = null
                        },
                        placeholder = { Text("Gõ tên để lọc...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .focusRequester(caregiverSearchFocus)
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Tự động ghép người chăm sóc phù hợp") },
                        onClick = {
                            selectedCaregiver = null
                            caregiverQuery = ""
                            caregiverDropdownExpanded = false
                        }
                    )
                    if (filteredCaregivers.isEmpty()) {
                        if (trimmedCaregiverQuery.isNotBlank()) {
                            DropdownMenuItem(
                                text = { Text("Dùng tên: \"$trimmedCaregiverQuery\"") },
                                onClick = {
                                    selectedCaregiver = null
                                    caregiverDropdownExpanded = false
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("Không có người chăm sóc phù hợp") },
                                enabled = false,
                                onClick = {}
                            )
                        }
                    } else {
                        filteredCaregivers.forEach { caregiver ->
                            DropdownMenuItem(
                                text = { Text(caregiver.fullName, fontWeight = FontWeight.Medium) },
                                onClick = {
                                    selectedCaregiver = caregiver
                                    caregiverQuery = caregiver.fullName
                                    caregiverDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = "Phương thức thanh toán",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PaymentMethod.entries.forEach { method ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPaymentMethod = method }
                            .padding(vertical = 2.dp)
                    ) {
                        RadioButton(
                            selected = selectedPaymentMethod == method,
                            onClick = { selectedPaymentMethod = method }
                        )
                        Text(
                            text = method.label,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }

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
                val draft = createdDraft!!
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Đã gửi yêu cầu tìm người chăm sóc cho ${draft.recipientName} (${draft.serviceName}).",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Người chăm sóc: ${draft.caregiverName ?: "Đang tự động ghép"} • Thanh toán: ${
                                PaymentMethod.entries.find { it.apiValue == draft.paymentMethod }?.label ?: draft.paymentMethod
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (draft.isNewRecipient) {
                            Text(
                                text = "Đã lưu ${draft.recipientName} vào danh sách người được chăm sóc.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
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

            if (createdDraft == null) {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        when {
                            effectiveRecipientName.isBlank() -> {
                                errorMessage = "Vui lòng chọn hoặc nhập tên người được chăm sóc"
                                return@Button
                            }
                            address.isBlank() -> {
                                errorMessage = "Vui lòng nhập địa chỉ thực hiện dịch vụ"
                                return@Button
                            }
                            startDateTime.isBlank() -> {
                                errorMessage = "Vui lòng nhập ngày và giờ bắt đầu"
                                return@Button
                            }
                        }

                        errorMessage = null
                        val isNewRecipientFlag = useNewRecipient || savedRecipients.none {
                            it.fullName.equals(effectiveRecipientName, ignoreCase = true)
                        }

                        val isCustomCaregiver = selectedCaregiver == null && effectiveCaregiverOption != null

                        val baseDraft = ServiceBookingDraft(
                            serviceName = category.name,
                            optionTitle = selectedOption.title,
                            timeSlot = selectedSlot,
                            recipientName = effectiveRecipientName,
                            address = address.trim(),
                            startDateTime = startDateTime.trim(),
                            note = note.trim(),
                            estimatedCost = estimatedCost,
                            status = "Đang tìm người chăm sóc",
                            paymentMethod = selectedPaymentMethod.apiValue,
                            isNewRecipient = isNewRecipientFlag,
                            caregiverId = selectedCaregiver?.id,
                            caregiverName = effectiveCaregiverOption?.fullName,
                            caregiverPhone = selectedCaregiver?.phone,
                            caregiverSpecialty = effectiveCaregiverOption?.specialty,
                            isNewCaregiver = isCustomCaregiver,
                            dispatchStatus = "SEARCHING_CAREGIVER"
                        )

                        isSubmitting = true
                        coroutineScope.launch {
                            val result = submitBookingAndFindCaregiver(
                                draft = baseDraft,
                                paymentMethod = selectedPaymentMethod,
                                selectedCaregiver = effectiveCaregiverOption
                            )
                            isSubmitting = false
                            result
                                .onSuccess { submittedDraft ->
                                    RecipientDirectoryStore.commitFromDraft(submittedDraft)
                                    createdDraft = submittedDraft
                                    onBookedSuccess(submittedDraft)
                                }
                                .onFailure { err ->
                                    errorMessage = err.message ?: "Không thể gửi yêu cầu đặt lịch"
                                }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Đặt lịch & tìm người chăm sóc")
                    }
                }
            }

            OutlinedButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Quay lại",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Quay lại")
            }
        }
    }
}