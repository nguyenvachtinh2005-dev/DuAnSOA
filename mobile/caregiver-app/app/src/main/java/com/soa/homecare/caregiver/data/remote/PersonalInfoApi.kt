package com.soa.homecare.caregiver.data.remote

import com.google.gson.annotations.SerializedName
import com.soa.homecare.caregiver.core.model.ApiResponse
import retrofit2.http.GET

interface PersonalInfoApi {
    @GET("api/accounts/profile")
    suspend fun load(): ApiResponse<PersonalInfo>

}

data class PersonalInfo(
    @SerializedName("full_name") val fullName: String?,
    val phone: String?,
    @SerializedName("date_of_birth") val dateOfBirth: String?,
    val gender: String?,
    @SerializedName("avatar_url") val avatarUrl: String?
)
