package com.soa.homecare.customer.feature.profile.data.model

import com.google.gson.annotations.SerializedName

data class ProfileEnvelopeResponse(
    @SerializedName("data")
    val data: UserProfileDto
)

data class UserProfileDto(
    @SerializedName("user_id")
    val userId: Long,
    @SerializedName("full_name")
    val fullName: String,
    @SerializedName("phone")
    val phone: String? = null,
    @SerializedName("date_of_birth")
    val dateOfBirth: String? = null,
    @SerializedName("gender")
    val gender: String? = null,
    @SerializedName("avatar_url")
    val avatarUrl: String? = null,
    @SerializedName("created_at")
    val createdAt: String? = null,
    @SerializedName("updated_at")
    val updatedAt: String? = null
) {
    val phoneNumber: String?
        get() = phone
}

data class UpdateProfileRequest(
    @SerializedName("full_name")
    val fullName: String,
    @SerializedName("phone")
    val phone: String? = null,
    @SerializedName("date_of_birth")
    val dateOfBirth: String? = null,
    @SerializedName("gender")
    val gender: String? = null,
    @SerializedName("avatar_url")
    val avatarUrl: String? = null
)