package com.soa.homecare.caregiver.feature.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soa.homecare.caregiver.core.media.rememberCameraCaptureController
import com.soa.homecare.caregiver.core.ui.components.DatePickerField
import com.soa.homecare.caregiver.ui.theme.CaregiverBorder
import com.soa.homecare.caregiver.ui.theme.CaregiverDark
import com.soa.homecare.caregiver.ui.theme.CaregiverPrimary
import com.soa.homecare.caregiver.ui.theme.CaregiverPrimarySoft
import com.soa.homecare.caregiver.ui.theme.CaregiverSurfaceVariant
import com.soa.homecare.caregiver.ui.theme.CaregiverTextMuted
import com.soa.homecare.caregiver.ui.theme.CaregiverTextSecondary

@Composable
fun CaregiverCredentialScreen(
    uiState: CaregiverRegisterUiState,
    onTitleChange: (String) -> Unit,
    onDocumentTypeSelect: (CredentialTypeOption) -> Unit,
    onDocumentCodeChange: (String) -> Unit,
    onIssuerChange: (String) -> Unit,
    onIssueDateChange: (String) -> Unit,
    onExpiryDateChange: (String) -> Unit,
    onPrepareCameraUri: (String) -> Unit,
    onCameraResult: (Boolean) -> Unit,
    onAddCredentialClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onCancelClick: () -> Unit,
    onRegisterSuccess: () -> Unit,
    onConsumeRegisterSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(uiState.isRegisterSuccess) {
        if (uiState.isRegisterSuccess) {
            onConsumeRegisterSuccess()
            onRegisterSuccess()
        }
    }

    val draft = uiState.currentCredential
    val isEditing = draft.editingId != null

    val dateFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = CaregiverSurfaceVariant,
        unfocusedContainerColor = CaregiverSurfaceVariant,
        disabledContainerColor = CaregiverSurfaceVariant,
        focusedBorderColor = CaregiverBorder,
        unfocusedBorderColor = CaregiverBorder,
        disabledBorderColor = CaregiverBorder,
        focusedTextColor = CaregiverTextSecondary,
        unfocusedTextColor = CaregiverTextSecondary,
        disabledTextColor = CaregiverTextSecondary
    )

    val cameraController = rememberCameraCaptureController(
        folderName = "credential_photos",
        filePrefix = "cred",
        onUriPrepared = { uri -> onPrepareCameraUri(uri.toString()) },
        onCaptured = { uri -> onCameraResult(uri != null) }
    )

    CaregiverAuthBackground {
        if (uiState.isLoading) {
            CircularProgressIndicator(color = CaregiverPrimary)
        } else {
            CaregiverAuthCard(modifier = modifier) {
                CaregiverBrandHeader(
                    title = if (isEditing) "Cập nhật bằng cấp / Chứng chỉ" else "Thêm bằng cấp / Chứng chỉ",
                    subtitle = "Bắt buộc chụp ảnh rõ nét. Ảnh và hồ sơ sẽ gửi lên hệ thống khi bấm Đăng ký."
                )
                Spacer(modifier = Modifier.height(20.dp))

                CaregiverInputField(
                    label = "Tên bằng cấp / chứng chỉ",
                    value = draft.title,
                    placeholder = "VD: Cử nhân Điều dưỡng, Chứng chỉ Sơ cấp cứu",
                    onValueChange = onTitleChange,
                    errorText = draft.titleError
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Loại giấy tờ",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CaregiverTextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CredentialTypeOption.entries.forEach { option ->
                            val selected = draft.documentType == option
                            FilterChip(
                                selected = selected,
                                onClick = { onDocumentTypeSelect(option) },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CaregiverPrimarySoft,
                                    selectedLabelColor = CaregiverDark,
                                    containerColor = CaregiverSurfaceVariant,
                                    labelColor = CaregiverTextSecondary
                                )
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                CaregiverInputField(
                    label = "Mã bằng / số hiệu (tùy chọn)",
                    value = draft.documentCode,
                    placeholder = "VD: 012345/ĐD",
                    onValueChange = onDocumentCodeChange
                )
                Spacer(modifier = Modifier.height(12.dp))

                CaregiverInputField(
                    label = "Nơi cấp (tùy chọn)",
                    value = draft.issuer,
                    placeholder = "VD: Đại học Y Dược",
                    onValueChange = onIssuerChange
                )
                Spacer(modifier = Modifier.height(12.dp))

                DatePickerField(
                    label = "Ngày cấp",
                    value = draft.issueDate,
                    placeholder = "YYYY-MM-DD",
                    onValueChange = onIssueDateChange,
                    fieldColors = dateFieldColors,
                    allowFutureDates = false,
                    errorText = draft.issueDateError
                )

                if (draft.documentType.hasExpiry) {
                    Spacer(modifier = Modifier.height(12.dp))
                    DatePickerField(
                        label = "Ngày hết hạn (nếu có)",
                        value = draft.expiryDate,
                        placeholder = "YYYY-MM-DD",
                        onValueChange = onExpiryDateChange,
                        fieldColors = dateFieldColors,
                        allowFutureDates = true,
                        errorText = draft.expiryDateError
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CaregiverSurfaceVariant),
                    border = BorderStroke(
                        1.dp,
                        if (draft.photoError != null) MaterialTheme.colorScheme.error else CaregiverBorder
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Ảnh chụp bằng cấp / chứng chỉ (Bắt buộc)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = CaregiverTextSecondary
                        )

                        if (draft.capturedPhotoUri != null) {
                            Text(
                                text = "Đã chụp ảnh thành công (chờ gửi khi bấm Đăng ký)",
                                style = MaterialTheme.typography.bodySmall,
                                color = CaregiverDark,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            Text(
                                text = "Chưa có ảnh chụp",
                                style = MaterialTheme.typography.bodySmall,
                                color = CaregiverTextMuted
                            )
                        }

                        if (draft.photoError != null) {
                            Text(
                                text = draft.photoError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        OutlinedButton(
                            onClick = { cameraController.launch() },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (draft.capturedPhotoUri == null) {
                                    "Chụp hình bằng cấp / chứng chỉ"
                                } else {
                                    "Chụp lại hình"
                                },
                                color = CaregiverDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (uiState.credentials.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Đã lưu tạm ${uiState.credentials.size} bằng cấp/chứng chỉ",
                        style = MaterialTheme.typography.bodySmall,
                        color = CaregiverDark,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (uiState.errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = uiState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                CaregiverAuthActionBar(
                    onAddCredentialClick = onAddCredentialClick,
                    onRegisterClick = onRegisterClick,
                    onCancelClick = onCancelClick,
                    addCredentialLabel = if (isEditing) "Cập nhật" else "Lưu tạm"
                )
            }
        }
    }
}