package com.soa.homecare.caregiver.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.soa.homecare.caregiver.ui.theme.CaregiverBorder
import com.soa.homecare.caregiver.ui.theme.CaregiverSurfaceVariant
import com.soa.homecare.caregiver.ui.theme.CaregiverTextMuted
import com.soa.homecare.caregiver.ui.theme.CaregiverTextPrimary
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun PasswordTextField(
    label: String,
    value: String,
    placeholder: String,
    isVisible: Boolean,
    onValueChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    fieldColors: TextFieldColors,
    errorText: String? = null,
    onFocusLost: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var wasFocused by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = CaregiverTextPrimary
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    color = CaregiverTextMuted.copy(alpha = 0.75f)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            visualTransformation = if (isVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                IconButton(onClick = onToggleVisibility) {
                    Icon(
                        imageVector = if (isVisible) {
                            Icons.Filled.VisibilityOff
                        } else {
                            Icons.Filled.Visibility
                        },
                        tint = CaregiverTextMuted,
                        contentDescription = if (isVisible) "Ẩn mật khẩu" else "Hiện mật khẩu"
                    )
                }
            },
            colors = fieldColors,
            modifier = Modifier
                .onFocusChanged { focusState ->
                    if (focusState.isFocused) {
                        wasFocused = true
                    } else if (wasFocused) {
                        wasFocused = false
                        onFocusLost?.invoke()
                    }
                }
                .fillMaxWidth()
        )
        if (errorText != null) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    fieldColors: TextFieldColors,
    allowFutureDates: Boolean = false,
    errorText: String? = null,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    val initialMillis = remember(value) {
        runCatching {
            if (value.isBlank()) null
            else LocalDate.parse(value).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull()
    }

    val todayEndUtcMillis = remember {
        LocalDate.now().plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() - 1
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return allowFutureDates || utcTimeMillis <= todayEndUtcMillis
            }

            override fun isSelectableYear(year: Int): Boolean {
                return allowFutureDates || year <= LocalDate.now().year
            }
        }
    )

    val stableDateFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = CaregiverSurfaceVariant,
        unfocusedContainerColor = CaregiverSurfaceVariant,
        disabledContainerColor = CaregiverSurfaceVariant,
        focusedBorderColor = if (errorText != null) MaterialTheme.colorScheme.error else CaregiverBorder,
        unfocusedBorderColor = if (errorText != null) MaterialTheme.colorScheme.error else CaregiverBorder,
        disabledBorderColor = if (errorText != null) MaterialTheme.colorScheme.error else CaregiverBorder,
        focusedTextColor = CaregiverTextPrimary,
        unfocusedTextColor = CaregiverTextPrimary,
        disabledTextColor = CaregiverTextPrimary,
        disabledPlaceholderColor = CaregiverTextMuted.copy(alpha = 0.75f),
        disabledTrailingIconColor = CaregiverTextMuted
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = CaregiverTextPrimary
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                readOnly = true,
                enabled = false,
                placeholder = {
                    Text(
                        text = placeholder,
                        color = CaregiverTextMuted.copy(alpha = 0.75f)
                    )
                },
                singleLine = true,
                isError = errorText != null,
                shape = RoundedCornerShape(10.dp),
                trailingIcon = {
                    if (value.isNotEmpty()) {
                        IconButton(onClick = { onValueChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                tint = CaregiverTextMuted,
                                contentDescription = "Xóa ngày"
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            tint = CaregiverTextMuted,
                            contentDescription = "Chọn ngày"
                        )
                    }
                },
                colors = stableDateFieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            // Lớp phủ mở dialog cho vùng nhập, chừa mép phải để nút Xóa ngày hoạt động độc lập
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { showDialog = true }
            )
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        tint = CaregiverTextMuted,
                        contentDescription = "Xóa ngày"
                    )
                }
            }
        }

        if (errorText != null) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }

    if (showDialog) {
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val formatted = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toString()
                            onValueChange(formatted)
                        }
                        showDialog = false
                    }
                ) {
                    Text("Chọn")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Hủy")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}