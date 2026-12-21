package com.soa.homecare.customer.feature.profile.data.model

data class UserProfileDto(
    val id: String,
    val fullName: String,
    val email: String,
    val phoneNumber: String,
    val avatarUrl: String? = null
)

data class UpdateProfileRequest(
    val fullName: String,
    val email: String,
    val phoneNumber: String,
    val avatarUrl: String? = null
)