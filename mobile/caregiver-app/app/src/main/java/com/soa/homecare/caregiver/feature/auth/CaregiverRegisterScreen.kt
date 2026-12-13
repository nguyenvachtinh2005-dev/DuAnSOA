package com.soa.homecare.caregiver.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun CaregiverRegisterScreen(
    uiState: CaregiverRegisterUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onToggleConfirmPasswordVisibility: () -> Unit,
    onRegisterClick: () -> Unit,
    onLoginClick: () -> Unit
) {
    BackHandler(enabled = uiState.isLoading) {}
    CaregiverAuthBackground {
        CaregiverAuthCard {
            val status = uiState.accountStatus
            if (status != null) {
                val description = when (status) {
                    "PENDING" -> "Tài khoản đang chờ duyệt. Bạn có thể đăng nhập sau khi được duyệt."
                    "ACTIVE" -> "Tài khoản đã được kích hoạt."
                    else -> "Trạng thái tài khoản: $status"
                }
                CaregiverBrandHeader("Đăng ký thành công", description)
                TextButton(onClick = onLoginClick) { Text("Về đăng nhập", color = CaregiverTealDark) }
            } else if (uiState.isLoading) {
                CircularProgressIndicator(color = CaregiverTeal)
            } else {
                CaregiverBrandHeader("Đăng ký người chăm sóc", "Tạo tài khoản Caregiver")
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CaregiverInputField("Email", uiState.email, "Nhập địa chỉ email", onEmailChange)
                    CaregiverInputField(
                        "Mật khẩu", uiState.password, "Tối thiểu 8 ký tự", onPasswordChange,
                        isPassword = true,
                        isPasswordVisible = uiState.isPasswordVisible,
                        onTogglePassword = onTogglePasswordVisibility
                    )
                    CaregiverInputField(
                        "Xác nhận mật khẩu", uiState.confirmPassword, "Nhập lại mật khẩu", onConfirmPasswordChange,
                        isPassword = true,
                        isPasswordVisible = uiState.isConfirmPasswordVisible,
                        onTogglePassword = onToggleConfirmPasswordVisibility
                    )
                    uiState.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(
                        onClick = onRegisterClick,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = CaregiverTeal, contentColor = Color.White)
                    ) { Text("Đăng ký") }
                }
                TextButton(onClick = onLoginClick) { Text("Về đăng nhập", color = CaregiverTealDark) }
            }
        }
    }
}
