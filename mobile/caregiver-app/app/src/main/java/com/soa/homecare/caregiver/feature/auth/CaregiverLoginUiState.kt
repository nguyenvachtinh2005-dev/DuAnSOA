package com.soa.homecare.caregiver.feature.auth

data class CaregiverLoginUiState(
    val identifier: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val identifierError: String? = null,
    val passwordError: String? = null,
    val errorMessage: String? = null,
    val isLoginSuccess: Boolean = false
)