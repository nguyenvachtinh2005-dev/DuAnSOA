package com.soa.homecare.caregiver.feature.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.soa.homecare.caregiver.core.ui.UiState
import com.soa.homecare.caregiver.core.ui.components.AppScreenScaffold
import com.soa.homecare.caregiver.core.ui.components.ErrorBannerView
import com.soa.homecare.caregiver.core.ui.components.LoadingBox

@Composable
fun CaregiverProfileScreen(
    state: CaregiverProfileUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEdit: () -> Unit,
    onFormChange: (CaregiverProfileForm) -> Unit,
    onCancelEdit: () -> Unit,
    onSave: () -> Unit
) {
    BackHandler(enabled = state.isSaving) {}
    AppScreenScaffold(
        title = "Hồ sơ của tôi",
        canNavigateBack = !state.isSaving,
        onNavigateBack = onBack
    ) {
        when (val loaded = state.profile) {
            UiState.Idle, UiState.Loading -> LoadingBox()
            is UiState.Error -> ErrorBannerView(message = loaded.message, onRetry = onRetry)
            is UiState.Success -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val profile = loaded.data
                val form = state.form
                if (profile == null) {
                    Text("Tạo hồ sơ chuyên môn", style = MaterialTheme.typography.titleLarge)
                } else {
                    ProfileValue("Trạng thái xác minh", verificationStatusLabel(profile.verificationStatus))
                    if (profile.verificationStatus == "REJECTED" && !profile.rejectionReason.isNullOrBlank()) {
                        ProfileValue("Lý do từ chối", profile.rejectionReason)
                    }
                }

                if (form != null) {
                    ProfileFields(form, enabled = !state.isSaving, onFormChange = onFormChange)
                    state.saveError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                    Button(onClick = onSave, enabled = !state.isSaving) {
                        Text(if (profile == null) "Tạo hồ sơ" else "Lưu thay đổi")
                    }
                    if (state.isSaving) CircularProgressIndicator()
                    if (profile != null) {
                        TextButton(onClick = onCancelEdit, enabled = !state.isSaving) { Text("Hủy sửa") }
                    }
                } else if (profile != null) {
                    ProfileValue("Giới thiệu", profile.introduction)
                    ProfileValue("Trình độ chuyên môn", profile.qualification)
                    ProfileValue("Số năm kinh nghiệm", profile.experienceYears.toString())
                    ProfileValue("Số giấy phép hành nghề", profile.licenseNumber)
                    Button(onClick = onEdit) { Text("Sửa hồ sơ") }
                }
            }
        }
    }
}

internal fun verificationStatusLabel(status: String?): String = when (status) {
    "PENDING" -> "Chờ xác minh"
    "APPROVED" -> "Đã xác minh"
    "REJECTED" -> "Bị từ chối"
    else -> status ?: "Chưa rõ"
}

@Composable
private fun ProfileValue(label: String, value: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(value?.takeIf { it.isNotBlank() } ?: "Chưa cung cấp")
    }
}

@Composable
private fun ProfileFields(
    form: CaregiverProfileForm,
    enabled: Boolean,
    onFormChange: (CaregiverProfileForm) -> Unit
) {
    OutlinedTextField(
        value = form.introduction,
        onValueChange = { onFormChange(form.copy(introduction = it)) },
        label = { Text("Giới thiệu") },
        enabled = enabled,
        minLines = 3,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = form.qualification,
        onValueChange = { onFormChange(form.copy(qualification = it)) },
        label = { Text("Trình độ chuyên môn") },
        enabled = enabled,
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = form.experienceYears,
        onValueChange = { onFormChange(form.copy(experienceYears = it)) },
        label = { Text("Số năm kinh nghiệm") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        enabled = enabled,
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = form.licenseNumber,
        onValueChange = { onFormChange(form.copy(licenseNumber = it)) },
        label = { Text("Số giấy phép hành nghề") },
        enabled = enabled,
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}
