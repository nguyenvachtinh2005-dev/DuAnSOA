package com.soa.homecare.customer.core.network

import com.google.gson.annotations.SerializedName
import com.soa.homecare.customer.core.model.ApiResponse
import com.soa.homecare.customer.core.model.AuthSessionData
import com.soa.homecare.customer.core.model.CreateProfileRequest
import com.soa.homecare.customer.core.model.RegisterCustomerRequest
import retrofit2.http.Body
import retrofit2.http.POST

data class BackendLoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String
)

interface AuthApiService {
    @POST("api/auth/login")
    suspend fun login(@Body request: BackendLoginRequest): ApiResponse<AuthSessionData>

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterCustomerRequest): ApiResponse<AuthSessionData>

    @POST("api/accounts/profile")
    suspend fun createProfile(
        @Body request: CreateProfileRequest
    ): ApiResponse<Any>
}