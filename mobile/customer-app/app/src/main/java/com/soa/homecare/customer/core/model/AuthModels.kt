package com.soa.homecare.customer.core.model

import com.google.gson.annotations.SerializedName

data class LoginRequest(
    val identifier: String,
    val password: String
)

data class RegisterCustomerRequest(
    val fullName: String,
    val email: String,
    val phone: String?,
    val dateOfBirth: String?,
    val gender: String?,
    val password: String,
    val role: String = "CUSTOMER"
)

data class AuthUserPayload(
    @SerializedName("id", alternate = ["userId"])
    val id: Long? = null,
    val email: String? = null,
    val role: String? = null,
    @SerializedName("accountStatus", alternate = ["account_status"])
    val accountStatus: String? = null,
    @SerializedName("emailVerified", alternate = ["email_verified"])
    val emailVerified: Boolean? = null
)

data class CreateProfileRequest(
    @SerializedName("user_id") val userId: Long,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("date_of_birth") val dateOfBirth: String? = null,
    @SerializedName("gender") val gender: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null
)

data class AuthSessionData(
    @SerializedName("userId", alternate = ["user_id"])
    val userId: Long? = null,
    @SerializedName("accessToken", alternate = ["token"])
    val accessToken: String? = null,
    val role: String? = null,
    @SerializedName("displayName", alternate = ["fullName", "name", "email"])
    val displayName: String? = null,
    @SerializedName("accountStatus", alternate = ["account_status"])
    val accountStatus: String? = "ACTIVE",
    val user: AuthUserPayload? = null
)