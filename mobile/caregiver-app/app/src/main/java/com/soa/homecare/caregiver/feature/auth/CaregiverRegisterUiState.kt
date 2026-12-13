package com.soa.homecare.caregiver.feature.auth

data class CaregiverRegisterUiState(
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val accountStatus: String? = null,
    val errorMessage: String? = null
)
