package com.soa.homecare.caregiver.feature.auth

enum class GenderOption(val apiValue: String, val label: String) {
    MALE("MALE", "Nam"),
    FEMALE("FEMALE", "Nữ"),
    OTHER("OTHER", "Khác")
}

enum class CredentialTypeOption(val apiValue: String, val label: String, val hasExpiry: Boolean) {
    DEGREE("DEGREE", "Bằng cấp", hasExpiry = false),
    CERTIFICATE("CERTIFICATE", "Chứng chỉ", hasExpiry = true)
}

enum class IdCardSide {
    FRONT,
    BACK
}

data class AddedCredential(
    val id: Long,
    val title: String,
    val documentType: CredentialTypeOption = CredentialTypeOption.CERTIFICATE,
    val documentCode: String = "",
    val issuer: String = "",
    val issueDate: String = "",
    val expiryDate: String = "",
    val photoUriString: String
)

data class CredentialDraft(
    val editingId: Long? = null,
    val title: String = "",
    val documentType: CredentialTypeOption = CredentialTypeOption.CERTIFICATE,
    val documentCode: String = "",
    val issuer: String = "",
    val issueDate: String = "",
    val expiryDate: String = "",
    val capturedPhotoUri: String? = null,
    val pendingCameraUri: String? = null,
    val titleError: String? = null,
    val issueDateError: String? = null,
    val expiryDateError: String? = null,
    val photoError: String? = null
)

data class CaregiverRegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val dateOfBirth: String = "",
    val gender: GenderOption? = null,
    val experienceYears: String = "0",
    val introduction: String = "",
    val idCardNumber: String = "",
    val idCardFrontUri: String? = null,
    val idCardBackUri: String? = null,
    val pendingIdCardSide: IdCardSide? = null,
    val pendingIdCardUri: String? = null,
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,
    val credentials: List<AddedCredential> = emptyList(),
    val currentCredential: CredentialDraft = CredentialDraft(),
    val isLoading: Boolean = false,
    val fullNameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val dateOfBirthError: String? = null,
    val idCardNumberError: String? = null,
    val idCardFrontError: String? = null,
    val idCardBackError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val errorMessage: String? = null,
    val isRegisterSuccess: Boolean = false
)