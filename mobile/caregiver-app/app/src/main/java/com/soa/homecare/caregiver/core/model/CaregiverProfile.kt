package com.soa.homecare.caregiver.core.model

import com.google.gson.annotations.SerializedName

data class CaregiverProfile(
    val id: Long,
    val introduction: String?,
    val qualification: String?,
    @SerializedName("experience_years") val experienceYears: Long,
    @SerializedName("license_number") val licenseNumber: String?,
    @SerializedName("verification_status") val verificationStatus: String?,
    @SerializedName("rejection_reason") val rejectionReason: String?
)

data class CaregiverProfileRequest(
    val introduction: String?,
    val qualification: String?,
    @SerializedName("experience_years") val experienceYears: Long,
    @SerializedName("license_number") val licenseNumber: String?
)
