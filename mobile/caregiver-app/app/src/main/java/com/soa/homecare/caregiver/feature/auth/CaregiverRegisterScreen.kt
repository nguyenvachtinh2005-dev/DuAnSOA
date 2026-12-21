package com.soa.homecare.caregiver.feature.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.soa.homecare.caregiver.core.media.rememberCameraCaptureController
import com.soa.homecare.caregiver.core.ui.components.DatePickerField
import com.soa.homecare.caregiver.core.validation.InputValidators
import com.soa.homecare.caregiver.ui.theme.CaregiverBorder
import com.soa.homecare.caregiver.ui.theme.CaregiverDark
import com.soa.homecare.caregiver.ui.theme.CaregiverDashboardTheme
import com.soa.homecare.caregiver.ui.theme.CaregiverPrimary
import com.soa.homecare.caregiver.ui.theme.CaregiverPrimarySoft
import com.soa.homecare.caregiver.ui.theme.CaregiverSurfaceVariant
import com.soa.homecare.caregiver.ui.theme.CaregiverTextMuted
import com.soa.homecare.caregiver.ui.theme.CaregiverTextSecondary

@Composable
fun CaregiverRegisterScreen(
    uiState: CaregiverRegisterUiState,
    onFullNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onDateOfBirthChange: (String) -> Unit,
    onGenderSelect: (GenderOption?) -> Unit,
    onExperienceYearsChange: (String) -> Unit,
    onIntroductionChange: (String) -> Unit,
    onIdCardNumberChange: (String) -> Unit,
    onPrepareIdCardCamera: (IdCardSide, String) -> Unit,
    onIdCardCameraResult: (Boolean) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onToggleConfirmPasswordVisibility: () -> Unit,
    onAddCredentialClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onCancelClick: () -> Unit,
    onLoginClick: () -> Unit,
    onRegisterSuccess: () -> Unit,
    onConsumeRegisterSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    onEmailFocusLost: () -> Unit = {},
    onPhoneFocusLost: () -> Unit = {},
    onDateOfBirthFocusLost: () -> Unit = {},
    onPasswordFocusLost: () -> Unit = {},
    onConfirmPasswordFocusLost: () -> Unit = {},
    onEditCredential: (Long) -> Unit = {},
    onRemoveCredential: (Long) -> Unit = {}
) {
    LaunchedEffect(uiState.isRegisterSuccess) {
        if (uiState.isRegisterSuccess) {
            onConsumeRegisterSuccess()
            onRegisterSuccess()
        }
    }

    val frontCamera = rememberCameraCaptureController(
        folderName = "id_card_photos",
        filePrefix = "cccd_front",
        onUriPrepared = { uri -> onPrepareIdCardCamera(IdCardSide.FRONT, uri.toString()) },
        onCaptured = { uri -> onIdCardCameraResult(uri != null) }
    )

    val backCamera = rememberCameraCaptureController(
        folderName = "id_card_photos",
        filePrefix = "cccd_back",
        onUriPrepared = { uri -> onPrepareIdCardCamera(IdCardSide.BACK, uri.toString()) },
        onCaptured = { uri -> onIdCardCameraResult(uri != null) }
    )

    CaregiverAuthBackground {
        if (uiState.isLoading) {
            CircularProgressIndicator(color = CaregiverPrimary)
        } else {
            CaregiverAuthCard(modifier = modifier) {
                CaregiverBrandHeader(
                    title = "Đăng ký người chăm sóc",
                    subtitle = "Tạo tài khoản, xác thực CCCD bắt buộc và bổ sung hồ sơ"
                )
                Spacer(modifier = Modifier.height(20.dp))

                CaregiverInputField(
                    label = "Họ và tên",
                    value = uiState.fullName,
                    placeholder = "Nhập họ và tên đầy đủ",
                    onValueChange = onFullNameChange,
                    errorText = uiState.fullNameError
                )
                Spacer(modifier = Modifier.height(12.dp))

                CaregiverInputField(
                    label = "Email",
                    value = uiState.email,
                    placeholder = "Nhập địa chỉ email",
                    onValueChange = onEmailChange,
                    errorText = uiState.emailError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    onFocusLost = onEmailFocusLost
                )
                Spacer(modifier = Modifier.height(12.dp))

                CaregiverInputField(
                    label = "Số điện thoại",
                    value = uiState.phone,
                    placeholder = "Nhập số điện thoại (10–11 số)",
                    onValueChange = { raw ->
                        onPhoneChange(InputValidators.PhoneFieldValidator.filterDigitsOnly(raw))
                    },
                    errorText = uiState.phoneError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    onFocusLost = onPhoneFocusLost
                )
                Spacer(modifier = Modifier.height(12.dp))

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

                DatePickerField(
                    label = "Ngày sinh",
                    value = uiState.dateOfBirth,
                    placeholder = "Chọn ngày (YYYY-MM-DD)",
                    onValueChange = onDateOfBirthChange,
                    fieldColors = dateFieldColors,
                    allowFutureDates = false,
                    errorText = uiState.dateOfBirthError
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Giới tính",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CaregiverTextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GenderOption.entries.forEach { option ->
                            val selected = uiState.gender == option
                            FilterChip(
                                selected = selected,
                                onClick = { onGenderSelect(if (selected) null else option) },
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
                    label = "Số CCCD / Căn cước (Bắt buộc)",
                    value = uiState.idCardNumber,
                    placeholder = "Nhập 12 chữ số CCCD",
                    onValueChange = onIdCardNumberChange,
                    errorText = uiState.idCardNumberError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Spacer(modifier = Modifier.height(12.dp))

                IdCardPhotoCard(
                    title = "Ảnh CCCD mặt trước (Bắt buộc)",
                    photoUri = uiState.idCardFrontUri,
                    errorText = uiState.idCardFrontError,
                    onCaptureClick = { frontCamera.launch() }
                )
                Spacer(modifier = Modifier.height(10.dp))

                IdCardPhotoCard(
                    title = "Ảnh CCCD mặt sau (Bắt buộc)",
                    photoUri = uiState.idCardBackUri,
                    errorText = uiState.idCardBackError,
                    onCaptureClick = { backCamera.launch() }
                )
                Spacer(modifier = Modifier.height(12.dp))

                CaregiverInputField(
                    label = "Số năm kinh nghiệm",
                    value = uiState.experienceYears,
                    placeholder = "0",
                    onValueChange = onExperienceYearsChange,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Spacer(modifier = Modifier.height(12.dp))

                CaregiverInputField(
                    label = "Giới thiệu ngắn",
                    value = uiState.introduction,
                    placeholder = "Mô tả kinh nghiệm chăm sóc...",
                    onValueChange = onIntroductionChange,
                    singleLine = false,
                    minLines = 2
                )
                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Bằng cấp / Chứng chỉ đã thêm (không bắt buộc)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CaregiverTextSecondary
                    )

                    if (uiState.credentials.isEmpty()) {
                        Text(
                            text = "Chưa có bằng cấp/chứng chỉ nào. Bấm nút bên dưới để chụp và lưu tạm.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CaregiverTextMuted
                        )
                    } else {
                        uiState.credentials.forEachIndexed { index, item ->
                            CredentialItemRow(
                                index = index,
                                item = item,
                                onEdit = { onEditCredential(item.id) },
                                onRemove = { onRemoveCredential(item.id) }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onAddCredentialClick,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "+ Thêm bằng cấp / chứng chỉ",
                            fontWeight = FontWeight.SemiBold,
                            color = CaregiverDark
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                CaregiverInputField(
                    label = "Mật khẩu",
                    value = uiState.password,
                    placeholder = "Nhập mật khẩu (tối thiểu 8 ký tự)",
                    onValueChange = onPasswordChange,
                    isPassword = true,
                    isPasswordVisible = uiState.isPasswordVisible,
                    onTogglePassword = onTogglePasswordVisibility,
                    errorText = uiState.passwordError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    onFocusLost = onPasswordFocusLost
                )
                Spacer(modifier = Modifier.height(12.dp))

                CaregiverInputField(
                    label = "Xác nhận mật khẩu",
                    value = uiState.confirmPassword,
                    placeholder = "Nhập lại mật khẩu",
                    onValueChange = onConfirmPasswordChange,
                    isPassword = true,
                    isPasswordVisible = uiState.isConfirmPasswordVisible,
                    onTogglePassword = onToggleConfirmPasswordVisibility,
                    errorText = uiState.confirmPasswordError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    onFocusLost = onConfirmPasswordFocusLost
                )

                if (uiState.errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = uiState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                CaregiverAuthActionBar(
                    onAddCredentialClick = onAddCredentialClick,
                    onRegisterClick = onRegisterClick,
                    onCancelClick = onCancelClick,
                    showAddCredentialButton = false
                )

                Spacer(modifier = Modifier.height(18.dp))

                val loginPrompt = buildAnnotatedString {
                    withStyle(SpanStyle(color = CaregiverTextMuted)) {
                        append("Đã có tài khoản? ")
                    }
                    withStyle(
                        SpanStyle(
                            color = CaregiverDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    ) {
                        append("Đăng nhập")
                    }
                }

                Text(
                    text = loginPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.clickable(onClick = onLoginClick)
                )
            }
        }
    }
}

@Composable
private fun IdCardPhotoCard(
    title: String,
    photoUri: String?,
    errorText: String?,
    onCaptureClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CaregiverSurfaceVariant),
        border = BorderStroke(
            1.dp,
            if (errorText != null) MaterialTheme.colorScheme.error else CaregiverBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = CaregiverTextSecondary
            )
            Text(
                text = if (photoUri != null) {
                    "Đã chụp ảnh thành công (chờ gửi khi bấm Đăng ký)"
                } else {
                    "Chưa có ảnh chụp"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (photoUri != null) CaregiverDark else CaregiverTextMuted,
                fontWeight = if (photoUri != null) FontWeight.Medium else FontWeight.Normal
            )
            if (errorText != null) {
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            OutlinedButton(
                onClick = onCaptureClick,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (photoUri == null) "Chụp ảnh" else "Chụp lại",
                    color = CaregiverDark,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
internal fun CredentialItemRow(
    index: Int,
    item: AddedCredential,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val meta = listOfNotNull(
        item.documentType.label,
        item.documentCode.takeIf { it.isNotBlank() }?.let { "Mã: $it" },
        item.issuer.takeIf { it.isNotBlank() },
        item.issueDate.takeIf { it.isNotBlank() }?.let { "Cấp: $it" },
        item.expiryDate.takeIf { it.isNotBlank() && item.documentType.hasExpiry }?.let { "Hết hạn: $it" }
    ).joinToString(" • ")

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CaregiverSurfaceVariant),
        border = BorderStroke(1.dp, CaregiverBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "#${index + 1}. ${item.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = CaregiverTextSecondary
                )
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = CaregiverTextMuted
                    )
                }
                Text(
                    text = "Đã chụp ảnh • Chờ gửi khi bấm Đăng ký",
                    style = MaterialTheme.typography.bodySmall,
                    color = CaregiverDark
                )
            }
            TextButton(onClick = onEdit) {
                Text("Sửa", color = CaregiverDark, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = onRemove) {
                Text("Xóa", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun CaregiverRegisterScreenPreview() {
    CaregiverDashboardTheme {
        CaregiverRegisterScreen(
            uiState = CaregiverRegisterUiState(),
            onFullNameChange = {},
            onEmailChange = {},
            onPhoneChange = {},
            onDateOfBirthChange = {},
            onGenderSelect = {},
            onExperienceYearsChange = {},
            onIntroductionChange = {},
            onIdCardNumberChange = {},
            onPrepareIdCardCamera = { _, _ -> },
            onIdCardCameraResult = {},
            onPasswordChange = {},
            onConfirmPasswordChange = {},
            onTogglePasswordVisibility = {},
            onToggleConfirmPasswordVisibility = {},
            onAddCredentialClick = {},
            onRegisterClick = {},
            onCancelClick = {},
            onLoginClick = {},
            onRegisterSuccess = {},
            onConsumeRegisterSuccess = {}
        )
    }
}