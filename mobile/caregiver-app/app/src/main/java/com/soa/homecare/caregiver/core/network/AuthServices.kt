package com.soa.homecare.caregiver.core.network

import com.soa.homecare.caregiver.core.model.ApiResponse
import com.soa.homecare.caregiver.core.model.AuthUserDto
import com.soa.homecare.caregiver.core.model.CaregiverProfileDto
import com.soa.homecare.caregiver.core.model.CreateAccountProfileRequest
import com.soa.homecare.caregiver.core.model.CreateCaregiverDocumentRequest
import com.soa.homecare.caregiver.core.model.CreateCaregiverProfileRequest
import com.soa.homecare.caregiver.core.model.LoginDataDto
import com.soa.homecare.caregiver.core.model.LoginRequest
import com.soa.homecare.caregiver.core.model.RegisterAccountRequest
import com.soa.homecare.caregiver.core.model.UploadResponseDto
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface AuthApiService {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<ApiResponse<LoginDataDto>>

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterAccountRequest): Response<ApiResponse<LoginDataDto>>

    @GET("api/auth/me")
    suspend fun getMe(): Response<ApiResponse<AuthUserDto>>
}

interface AccountApiService {
    @POST("api/account/profile")
    suspend fun createProfile(@Body request: CreateAccountProfileRequest): Response<ApiResponse<Unit>>
}

interface CaregiverApiService {
    @Multipart
    @POST("api/caregivers/uploads")
    suspend fun uploadImage(
        @Part file: MultipartBody.Part
    ): Response<ApiResponse<UploadResponseDto>>

    @POST("api/caregivers/profiles")
    suspend fun createProfile(
        @Body request: CreateCaregiverProfileRequest
    ): Response<ApiResponse<CaregiverProfileDto>>

    @POST("api/caregivers/profiles/{id}/documents")
    suspend fun addDocument(
        @Path("id") profileId: Long,
        @Body request: CreateCaregiverDocumentRequest
    ): Response<ApiResponse<Unit>>
}