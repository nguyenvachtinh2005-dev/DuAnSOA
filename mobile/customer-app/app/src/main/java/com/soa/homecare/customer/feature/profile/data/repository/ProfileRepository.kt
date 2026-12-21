package com.soa.homecare.customer.feature.profile.data.repository

import com.soa.homecare.customer.feature.profile.data.model.UpdateProfileRequest
import com.soa.homecare.customer.feature.profile.data.model.UserProfileDto
import com.soa.homecare.customer.feature.profile.data.remote.ProfileApiService

class ProfileRepository(private val api: ProfileApiService) {

    private var cachedProfile = UserProfileDto(
        id = "USR_01",
        fullName = "Trần Trương Thạch",
        email = "thach.cntt46e@example.com",
        phoneNumber = "0900000000",
        avatarUrl = null
    )

    suspend fun getMyProfile(): Result<UserProfileDto> = try {
        val response = api.getMyProfile()
        if (response.data != null) {
            cachedProfile = response.data
            Result.success(response.data)
        } else {
            Result.success(cachedProfile)
        }
    } catch (e: Exception) {
        // Fallback để test giao diện chỉnh sửa hồ sơ khi chưa bật server 10.0.2.2:3000
        Result.success(cachedProfile)
    }

    suspend fun updateProfile(request: UpdateProfileRequest): Result<UserProfileDto> = try {
        val response = api.updateMyProfile(request)
        if (response.data != null) {
            cachedProfile = response.data
            Result.success(response.data)
        } else {
            Result.failure(Exception(response.message ?: "Cập nhật thất bại"))
        }
    } catch (e: Exception) {
        // Lưu tạm vào bộ nhớ cục bộ khi test offline để kiểm tra luồng cập nhật trên UI
        cachedProfile = cachedProfile.copy(
            fullName = request.fullName,
            email = request.email,
            phoneNumber = request.phoneNumber,
            avatarUrl = request.avatarUrl
        )
        Result.success(cachedProfile)
    }
}