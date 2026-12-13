package com.soa.homecare.customer.feature.profile.data.remote

import com.soa.homecare.customer.core.model.ApiResponse
import com.soa.homecare.customer.feature.profile.data.model.UpdateProfileRequest
import com.soa.homecare.customer.feature.profile.data.model.UserProfileDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT

interface ProfileApiService {
    @GET("api/v1/users/me")
    suspend fun getMyProfile(): ApiResponse<UserProfileDto>

    @PUT("api/v1/users/me")
    suspend fun updateMyProfile(@Body request: UpdateProfileRequest): ApiResponse<UserProfileDto>
}