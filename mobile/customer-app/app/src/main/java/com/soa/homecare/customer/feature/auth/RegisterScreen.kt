package com.soa.homecare.customer.feature.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.soa.homecare.customer.core.ui.components.DatePickerField
import com.soa.homecare.customer.core.ui.components.LoadingBox
import com.soa.homecare.customer.core.ui.components.PasswordTextField
import com.soa.homecare.customer.core.validation.InputValidators
import com.soa.homecare.customer.ui.theme.CustomerappTheme
import com.soa.homecare.customer.ui.theme.HomeCareAccent
import com.soa.homecare.customer.ui.theme.HomeCareBackground
import com.soa.homecare.customer.ui.theme.HomeCareBorder
import com.soa.homecare.customer.ui.theme.HomeCareDark
import com.soa.homecare.customer.ui.theme.HomeCarePrimary
import com.soa.homecare.customer.ui.theme.HomeCarePrimarySoft
import com.soa.homecare.customer.ui.theme.HomeCareSurface
import com.soa.homecare.customer.ui.theme.HomeCareSurfaceVariant
import com.soa.homecare.customer.ui.theme.HomeCareTextMuted
import com.soa.homecare.customer.ui.theme.HomeCareTextPrimary

@Composable
fun RegisterScreen(
    uiState: RegisterUiState,
    onFullNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onEmailBlur: () -> Unit = {},
    onPhoneChange: (String) -> Unit,
    onPhoneBlur: () -> Unit = {},
    onDateOfBirthChange: (String) -> Unit,
    onGenderSelect: (GenderOption?) -> Unit,
    onPasswordChange: (String) -> Unit,
    onPasswordBlur: () -> Unit = {},
    onConfirmPasswordChange: (String) -> Unit,
    onConfirmPasswordBlur: () -> Unit = {},
    onTogglePasswordVisibility: () -> Unit,
    onToggleConfirmPasswordVisibility: () -> Unit,
    onRegisterClick: () -> Unit,
    onLoginClick: () -> Unit,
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

    val backgroundBrush = Brush.linearGradient(
        colors = listOf(
            HomeCarePrimarySoft,
            HomeCareBackground,
            HomeCareSurfaceVariant
        )
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = HomeCareSurfaceVariant,
        unfocusedContainerColor = HomeCareSurfaceVariant,
        errorContainerColor = HomeCareSurfaceVariant,
        focusedBorderColor = HomeCarePrimary,
        unfocusedBorderColor = HomeCareBorder,
        errorBorderColor = HomeCareBorder,
        focusedTextColor = HomeCareTextPrimary,
        unfocusedTextColor = HomeCareTextPrimary,
        errorTextColor = HomeCareTextPrimary,
        cursorColor = HomeCarePrimary
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        if (uiState.isLoading) {
            LoadingBox(message = "Đang tạo tài khoản...")
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = HomeCareSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                border = BorderStroke(1.dp, HomeCareBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(HomeCarePrimary, HomeCareDark)
                                )
                            )
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Home Care",
                            color = HomeCareAccent,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Đăng ký tài khoản",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = HomeCareTextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Tạo tài khoản khách hàng để đặt lịch chăm sóc sức khỏe",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HomeCareTextMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    LabeledField(
                        label = "Họ và tên",
                        value = uiState.fullName,
                        placeholder = "Nhập họ và tên đầy đủ",
                        onValueChange = onFullNameChange,
                        fieldColors = fieldColors
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    LabeledField(
                        label = "Email",
                        value = uiState.email,
                        placeholder = "Nhập địa chỉ email",
                        onValueChange = onEmailChange,
                        onFocusLost = onEmailBlur,
                        fieldColors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        errorText = uiState.emailError
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    LabeledField(
                        label = "Số điện thoại",
                        value = uiState.phone,
                        placeholder = "Nhập số điện thoại (VD: 0912345678)",
                        onValueChange = { raw ->
                            onPhoneChange(InputValidators.PhoneFieldValidator.filterDigitsOnly(raw))
                        },
                        onFocusLost = onPhoneBlur,
                        fieldColors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        errorText = uiState.phoneError
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    DatePickerField(
                        label = "Ngày sinh",
                        value = uiState.dateOfBirth,
                        placeholder = "Chọn ngày",
                        onValueChange = onDateOfBirthChange,
                        fieldColors = fieldColors,
                        allowFutureDates = false
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Giới tính",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = HomeCareTextPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GenderOption.entries.forEach { option ->
                                val selected = uiState.gender == option
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onGenderSelect(if (selected) null else option)
                                    },
                                    label = { Text(option.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = HomeCarePrimarySoft,
                                        selectedLabelColor = HomeCareDark,
                                        containerColor = HomeCareSurfaceVariant,
                                        labelColor = HomeCareTextPrimary
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    PasswordTextField(
                        label = "Mật khẩu",
                        value = uiState.password,
                        placeholder = "Nhập mật khẩu (tối thiểu 6 ký tự)",
                        isVisible = uiState.isPasswordVisible,
                        onValueChange = onPasswordChange,
                        onToggleVisibility = onTogglePasswordVisibility,
                        fieldColors = fieldColors,
                        errorText = uiState.passwordError,
                        onFocusLost = onPasswordBlur
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    PasswordTextField(
                        label = "Xác nhận mật khẩu",
                        value = uiState.confirmPassword,
                        placeholder = "Nhập lại mật khẩu",
                        isVisible = uiState.isConfirmPasswordVisible,
                        onValueChange = onConfirmPasswordChange,
                        onToggleVisibility = onToggleConfirmPasswordVisibility,
                        fieldColors = fieldColors,
                        errorText = uiState.confirmPasswordError,
                        onFocusLost = onConfirmPasswordBlur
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

                    Button(
                        onClick = onRegisterClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HomeCarePrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = "Đăng ký",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    val loginText = buildAnnotatedString {
                        withStyle(SpanStyle(color = HomeCareTextMuted)) {
                            append("Đã có tài khoản? ")
                        }
                        withStyle(
                            SpanStyle(
                                color = HomeCareDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        ) {
                            append("Đăng nhập")
                        }
                    }

                    Text(
                        text = loginText,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.clickable(onClick = onLoginClick)
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    fieldColors: androidx.compose.material3.TextFieldColors,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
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
            color = HomeCareTextPrimary
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    color = HomeCareTextMuted.copy(alpha = 0.75f)
                )
            },
            singleLine = true,
            keyboardOptions = keyboardOptions,
            shape = RoundedCornerShape(10.dp),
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

@Preview(showBackground = true, widthDp = 390, heightDp = 960)
@Composable
private fun RegisterScreenPreview() {
    CustomerappTheme(dynamicColor = false) {
        RegisterScreen(
            uiState = RegisterUiState(),
            onFullNameChange = {},
            onEmailChange = {},
            onPhoneChange = {},
            onDateOfBirthChange = {},
            onGenderSelect = {},
            onPasswordChange = {},
            onConfirmPasswordChange = {},
            onTogglePasswordVisibility = {},
            onToggleConfirmPasswordVisibility = {},
            onRegisterClick = {},
            onLoginClick = {},
            onRegisterSuccess = {},
            onConsumeRegisterSuccess = {}
        )
    }
}