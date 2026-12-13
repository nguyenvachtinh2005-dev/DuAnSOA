package com.soa.homecare.caregiver.core.model

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterCaregiverRequest(
    val email: String,
    val password: String,
    val role: String = "CAREGIVER"
)

data class AuthSessionData(
    val accessToken: String,
    val role: String, // "CAREGIVER"
    val displayName: String,
    val accountStatus: String = "ACTIVE"
)
