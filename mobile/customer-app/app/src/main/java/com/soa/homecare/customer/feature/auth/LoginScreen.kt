package com.soa.homecare.customer.feature.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import com.soa.homecare.customer.core.ui.components.LoadingBox
import com.soa.homecare.customer.core.ui.components.PasswordTextField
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
fun LoginScreen(
    uiState: LoginUiState,
    onIdentifierChange: (String) -> Unit,
    onIdentifierBlur: () -> Unit = {},
    onPasswordChange: (String) -> Unit,
    onPasswordBlur: () -> Unit = {},
    onTogglePasswordVisibility: () -> Unit,
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit = {},
    onLoginSuccess: () -> Unit,
    onConsumeLoginSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(uiState.isLoginSuccess) {
        if (uiState.isLoginSuccess) {
            onConsumeLoginSuccess()
            onLoginSuccess()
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
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        if (uiState.isLoading) {
            LoadingBox(message = "Đang đăng nhập...")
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
                        .padding(horizontal = 24.dp, vertical = 32.dp),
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

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Đăng nhập",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = HomeCareTextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Chào mừng bạn đến với hệ thống đặt lịch chăm sóc sức khỏe tại nhà",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HomeCareTextMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    var wasEmailFocused by remember { mutableStateOf(false) }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Email",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = HomeCareTextPrimary
                        )
                        OutlinedTextField(
                            value = uiState.identifier,
                            onValueChange = onIdentifierChange,
                            placeholder = {
                                Text(
                                    text = "Nhập địa chỉ email",
                                    color = HomeCareTextMuted.copy(alpha = 0.75f)
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .onFocusChanged { state ->
                                    if (state.isFocused) {
                                        wasEmailFocused = true
                                    } else if (wasEmailFocused) {
                                        wasEmailFocused = false
                                        onIdentifierBlur()
                                    }
                                }
                                .fillMaxWidth()
                        )
                        if (uiState.emailError != null) {
                            Text(
                                text = uiState.emailError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    PasswordTextField(
                        label = "Mật khẩu",
                        value = uiState.password,
                        placeholder = "Nhập mật khẩu",
                        isVisible = uiState.isPasswordVisible,
                        onValueChange = onPasswordChange,
                        onToggleVisibility = onTogglePasswordVisibility,
                        fieldColors = fieldColors,
                        errorText = uiState.passwordError,
                        onFocusLost = onPasswordBlur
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
                        onClick = onLoginClick,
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
                            text = "Đăng nhập",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    val registerText = buildAnnotatedString {
                        withStyle(SpanStyle(color = HomeCareTextMuted)) {
                            append("Chưa có tài khoản? ")
                        }
                        withStyle(
                            SpanStyle(
                                color = HomeCareDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        ) {
                            append("Đăng ký tài khoản")
                        }
                    }

                    Text(
                        text = registerText,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.clickable(onClick = onRegisterClick)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun LoginScreenPreview() {
    CustomerappTheme(dynamicColor = false) {
        LoginScreen(
            uiState = LoginUiState(),
            onIdentifierChange = {},
            onPasswordChange = {},
            onTogglePasswordVisibility = {},
            onLoginClick = {},
            onRegisterClick = {},
            onLoginSuccess = {},
            onConsumeLoginSuccess = {}
        )
    }
}