package com.soa.homecare.customer.feature.profile.data.remote

import com.soa.homecare.customer.feature.profile.data.model.ProfileEnvelopeResponse
import com.soa.homecare.customer.feature.profile.data.model.UpdateProfileRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PUT

interface ProfileApiService {
    @GET("api/profile/me")
    suspend fun getMyProfile(
        @Header("x-user-id") userId: Long = 1L
    ): ProfileEnvelopeResponse

    @PUT("api/profile/me")
    suspend fun updateProfile(
        @Header("x-user-id") userId: Long = 1L,
        @Body request: UpdateProfileRequest
    ): ProfileEnvelopeResponse
}