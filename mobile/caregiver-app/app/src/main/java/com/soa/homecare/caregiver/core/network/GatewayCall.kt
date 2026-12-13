package com.soa.homecare.caregiver.core.network

import com.soa.homecare.caregiver.core.model.ApiResponse
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

internal suspend fun <T> gatewayCall(call: suspend () -> ApiResponse<T>): Result<T?> {
    return try {
        val response = call()
        if (response.success == true) Result.success(response.data)
        else Result.failure(IllegalStateException(response.message ?: "Yêu cầu thất bại."))
    } catch (error: CancellationException) {
        throw error
    } catch (error: HttpException) {
        val message = NetworkErrorMapper.readErrorResponse(error)?.message
            ?.takeIf { error.code() in 400..499 && it.isNotBlank() }
            ?: NetworkErrorMapper.toMessage(error)
        Result.failure(IllegalStateException(message, error))
    } catch (error: IOException) {
        Result.failure(IllegalStateException(NetworkErrorMapper.toMessage(error), error))
    } catch (error: Exception) {
        Result.failure(IllegalStateException("Phản hồi từ máy chủ không hợp lệ.", error))
    }
}

internal fun <T : Any> Result<T?>.requireData(): Result<T> =
    mapCatching { checkNotNull(it) { "Phản hồi thiếu dữ liệu." } }
