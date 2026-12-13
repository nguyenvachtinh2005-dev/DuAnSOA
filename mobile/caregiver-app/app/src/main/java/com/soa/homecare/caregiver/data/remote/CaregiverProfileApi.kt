package com.soa.homecare.caregiver.data.remote

import com.soa.homecare.caregiver.core.model.ApiResponse
import com.soa.homecare.caregiver.core.model.CaregiverProfile
import com.soa.homecare.caregiver.core.model.CaregiverProfileRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface CaregiverProfileApi {
    @GET("api/caregivers/profiles/me")
    suspend fun getMyProfile(): ApiResponse<CaregiverProfile>

    @POST("api/caregivers/profiles")
    suspend fun createProfile(@Body request: CaregiverProfileRequest): ApiResponse<CaregiverProfile>

    @PUT("api/caregivers/profiles/{id}")
    suspend fun updateProfile(
        @Path("id") id: Long,
        @Body request: CaregiverProfileRequest
    ): ApiResponse<CaregiverProfile>
}
