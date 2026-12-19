package com.soa.homecare.caregiver.core.model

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