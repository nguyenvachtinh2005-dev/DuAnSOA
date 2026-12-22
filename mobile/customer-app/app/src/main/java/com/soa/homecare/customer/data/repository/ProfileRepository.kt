package com.soa.homecare.customer.data.repository

import com.soa.homecare.customer.core.model.UpdateProfileRequest
import com.soa.homecare.customer.core.model.UserProfileDto
import com.soa.homecare.customer.core.network.NetworkErrorMapper
import com.soa.homecare.customer.core.network.ProfileApiService

class ProfileRepository(private val api: ProfileApiService) {

    suspend fun getMyProfile(): Result<UserProfileDto> = try {
        val response = api.getMyProfile()
        val profile = response.data
        if (response.success != false && profile != null) {
            Result.success(profile)
        } else {
            Result.failure(Exception(response.message ?: "Không tải được thông tin cá nhân."))
        }
    } catch (e: Exception) {
        Result.failure(Exception(NetworkErrorMapper.toMessage(e)))
    }

    suspend fun updateProfile(request: UpdateProfileRequest): Result<UserProfileDto> = try {
        val response = api.updateMyProfile(request)
        val profile = response.data
        if (response.success != false && profile != null) {
            Result.success(profile)
        } else {
            Result.failure(Exception(response.message ?: "Cập nhật thông tin cá nhân thất bại."))
        }
    } catch (e: Exception) {
        Result.failure(Exception(NetworkErrorMapper.toMessage(e)))
    }
}