package com.soa.homecare.caregiver.data.remote

import com.soa.homecare.caregiver.core.model.ApiResponse
import com.soa.homecare.caregiver.core.model.LoginRequest
import com.soa.homecare.caregiver.core.model.RegisterCaregiverRequest
import retrofit2.http.Body
import retrofit2.http.POST

interface CaregiverLoginApi {
    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterCaregiverRequest): ApiResponse<RegisterData>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<LoginData>
}

data class RegisterData(val role: String?, val accountStatus: String?)

data class LoginData(
    val token: String?,
    val user: LoginUser?
)

data class LoginUser(
    val email: String?,
    val role: String?,
    val accountStatus: String?
)
