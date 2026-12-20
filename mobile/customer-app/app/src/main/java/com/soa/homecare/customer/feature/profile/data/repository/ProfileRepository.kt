package com.soa.homecare.customer.feature.profile.data.repository

import com.soa.homecare.customer.feature.profile.data.model.UpdateProfileRequest
import com.soa.homecare.customer.feature.profile.data.model.UserProfileDto
import com.soa.homecare.customer.feature.profile.data.remote.ProfileApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ProfileRepository(
    private val apiService: ProfileApiService,
    private val defaultUserId: Long = 1L
) {
    suspend fun getMyProfile(userId: Long = defaultUserId): Result<UserProfileDto> =
        withContext(Dispatchers.IO) {
            runCatching { apiService.getMyProfile(userId).data }
        }

    suspend fun updateProfile(
        request: UpdateProfileRequest
    ): Result<UserProfileDto> = updateProfile(defaultUserId, request)

    suspend fun updateProfile(
        userId: Long,
        request: UpdateProfileRequest
    ): Result<UserProfileDto> = withContext(Dispatchers.IO) {
        runCatching { apiService.updateProfile(userId, request).data }
    }
}