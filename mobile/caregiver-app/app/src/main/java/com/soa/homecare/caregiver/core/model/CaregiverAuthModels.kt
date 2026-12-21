package com.soa.homecare.caregiver.core.model

data class LoginRequest(
    val identifier: String,
    val password: String
)

data class CredentialUploadItem(
    val title: String,
    val documentType: String = "CERTIFICATE", // "DEGREE" | "CERTIFICATE"
    val documentCode: String? = null,
    val issuer: String? = null,
    val issueDate: String? = null, // YYYY-MM-DD
    val expiryDate: String? = null, // YYYY-MM-DD, bắt buộc null nếu là DEGREE
    val photoUriString: String
)

data class RegisterCaregiverRequest(
    val fullName: String,
    val email: String,
    val phone: String?,
    val dateOfBirth: String?,
    val gender: String?, // "MALE" | "FEMALE" | "OTHER" | null
    val experienceYears: Int = 0,
    val introduction: String?,
    val idCardNumber: String, // Bắt buộc (map vào license_number)
    val idCardFrontUri: String, // Bắt buộc
    val idCardBackUri: String, // Bắt buộc
    val credentials: List<CredentialUploadItem> = emptyList(),
    val password: String
)

data class AuthSessionData(
    val accessToken: String,
    val role: String, // "CAREGIVER"
    val displayName: String,
    val accountStatus: String = "ACTIVE"
)

data class AuthUserDto(
    val id: Long? = null,
    val email: String? = null,
    val role: String? = null,
    val accountStatus: String? = null,
    val fullName: String? = null
)

data class LoginDataDto(
    val accessToken: String? = null,
    val token: String? = null,
    val role: String? = null,
    val accountStatus: String? = null,
    val user: AuthUserDto? = null
)

data class RegisterAccountRequest(
    val email: String,
    val password: String,
    val role: String = "CAREGIVER"
)