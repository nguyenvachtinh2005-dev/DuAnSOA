package com.soa.homecare.caregiver.core.model

import com.google.gson.annotations.SerializedName

data class CaregiverProfileSummary(
    val qualification: String,
    val experienceYears: Int,
    val licenseNumber: String,
    val verificationStatus: String,
    val rejectionReason: String? = null
)

data class CaregiverBookingSummary(
    val bookingId: Long,
    val serviceName: String,
    val timeRangeLabel: String,
    val status: String,
    val isCurrent: Boolean
)

data class CaregiverHomeOverview(
    val accountHolderName: String? = null,
    val profile: CaregiverProfileSummary? = null,
    val featuredBooking: CaregiverBookingSummary? = null
)

data class CreateAccountProfileRequest(
    @SerializedName("user_id") val userId: Long,
    @SerializedName("full_name") val fullName: String,
    val phone: String?,
    @SerializedName("date_of_birth") val dateOfBirth: String?,
    val gender: String?
)

data class CreateCaregiverProfileRequest(
    val introduction: String?,
    val qualification: String?,
    @SerializedName("experience_years") val experienceYears: Int,
    @SerializedName("license_number") val licenseNumber: String?,
    @SerializedName("id_card_front_url") val idCardFrontUrl: String?,
    @SerializedName("id_card_back_url") val idCardBackUrl: String?
)

data class CaregiverProfileDto(
    val id: Long
)

data class CreateCaregiverDocumentRequest(
    @SerializedName("document_type") val documentType: String,
    @SerializedName("document_name") val documentName: String,
    @SerializedName("document_code") val documentCode: String?,
    val issuer: String?,
    @SerializedName("issue_date") val issueDate: String?,
    @SerializedName("expiry_date") val expiryDate: String?,
    @SerializedName("document_url") val documentUrl: String
)

data class UploadResponseDto(
    val url: String? = null
)