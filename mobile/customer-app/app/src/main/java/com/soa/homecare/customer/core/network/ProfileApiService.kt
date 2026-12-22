package com.soa.homecare.customer.core.network

import com.soa.homecare.customer.core.model.ApiResponse
import com.soa.homecare.customer.core.model.UpdateProfileRequest
import com.soa.homecare.customer.core.model.UserProfileDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT

interface ProfileApiService {
    @GET("api/accounts/me")
    suspend fun getMyProfile(): ApiResponse<UserProfileDto>

    @PUT("api/accounts/me")
    suspend fun updateMyProfile(@Body request: UpdateProfileRequest): ApiResponse<UserProfileDto>
}