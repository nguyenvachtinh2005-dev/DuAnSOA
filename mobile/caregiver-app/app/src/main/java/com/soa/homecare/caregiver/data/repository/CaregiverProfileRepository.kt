package com.soa.homecare.caregiver.data.repository

import com.soa.homecare.caregiver.core.model.ApiResponse
import com.soa.homecare.caregiver.core.model.CaregiverProfile
import com.soa.homecare.caregiver.core.model.CaregiverProfileRequest
import com.soa.homecare.caregiver.core.network.NetworkErrorMapper
import com.soa.homecare.caregiver.data.remote.CaregiverProfileApi
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

class CaregiverProfileRepository(private val api: CaregiverProfileApi) {
    suspend fun load(): Result<CaregiverProfile?> = request(allowMissingProfile = true) {
        api.getMyProfile()
    }

    suspend fun save(id: Long?, request: CaregiverProfileRequest): Result<CaregiverProfile?> =
        request {
            if (id == null) api.createProfile(request) else api.updateProfile(id, request)
        }

    private suspend fun request(
        allowMissingProfile: Boolean = false,
        call: suspend () -> ApiResponse<CaregiverProfile>
    ): Result<CaregiverProfile?> {
        return try {
            val response = call()
            val profile = response.data
            when {
                response.success != true -> Result.failure(
                    IllegalStateException(response.message ?: "Yêu cầu hồ sơ thất bại.")
                )
                profile == null || profile.id <= 0 -> Result.failure(
                    IllegalStateException("Phản hồi hồ sơ không hợp lệ.")
                )
                else -> Result.success(profile)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: HttpException) {
            val response = NetworkErrorMapper.readErrorResponse(error)
            if (allowMissingProfile && error.code() == 404 && response?.success == false &&
                response.message == "Bạn chưa tạo hồ sơ người chăm sóc"
            ) {
                return Result.success(null)
            }
            val message = response?.message?.takeIf { error.code() in 400..499 && it.isNotBlank() }
                ?: NetworkErrorMapper.toMessage(error)
            Result.failure(IllegalStateException(message, error))
        } catch (error: IOException) {
            Result.failure(IllegalStateException(NetworkErrorMapper.toMessage(error), error))
        } catch (error: Exception) {
            Result.failure(IllegalStateException("Phản hồi hồ sơ không hợp lệ.", error))
        }
    }
}
