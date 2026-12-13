package com.soa.homecare.caregiver.data.repository

import android.util.Log
import com.soa.homecare.caregiver.core.model.AuthSessionData
import com.soa.homecare.caregiver.core.model.LoginRequest
import com.soa.homecare.caregiver.core.model.RegisterCaregiverRequest
import com.soa.homecare.caregiver.core.network.NetworkErrorMapper
import com.soa.homecare.caregiver.core.session.SessionManager
import com.soa.homecare.caregiver.data.remote.CaregiverLoginApi
import com.soa.homecare.caregiver.domain.repository.CaregiverAuthRepository
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

class GatewayCaregiverAuthRepository(
    private val loginApi: CaregiverLoginApi,
    private val sessionManager: SessionManager
) : CaregiverAuthRepository {

    override suspend fun login(request: LoginRequest): Result<AuthSessionData> {
        val response = try {
            loginApi.login(request)
        } catch (error: CancellationException) {
            throw error
        } catch (error: HttpException) {
            val apiMessage = NetworkErrorMapper.readErrorResponse(error)?.message
            val message = apiMessage?.takeIf { it.isNotBlank() } ?: if (error.code() == 401) {
                "Email hoặc mật khẩu không chính xác."
            } else {
                NetworkErrorMapper.toMessage(error)
            }
            return Result.failure(IllegalStateException(message, error))
        } catch (error: IOException) {
            val frames = error.stackTrace
            val stage = when {
                frames.any { it.methodName == "connectSocket" || it.methodName == "socketConnect" } -> "connect"
                frames.any { it.methodName == "readResponseHeaders" } -> "response headers"
                else -> "network I/O"
            }
            Log.w("CaregiverLogin", "POST /api/auth/login failed during $stage: ${error.javaClass.simpleName}")
            return Result.failure(IllegalStateException(NetworkErrorMapper.toMessage(error), error))
        } catch (error: Exception) {
            return Result.failure(IllegalStateException("Phản hồi đăng nhập không hợp lệ.", error))
        }

        if (response.success != true) {
            val message = response.message?.takeIf { it.isNotBlank() } ?: "Đăng nhập thất bại."
            return Result.failure(IllegalStateException(message))
        }

        val token = response.data?.token?.takeIf { it.isNotBlank() }
        val user = response.data?.user
        val role = user?.role
        if (token == null || user == null || role.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Phản hồi đăng nhập không hợp lệ."))
        }
        if (role != "CAREGIVER") {
            return Result.failure(IllegalStateException("Chỉ tài khoản người chăm sóc mới có thể đăng nhập."))
        }

        val sessionData = AuthSessionData(
            accessToken = token,
            role = role,
            displayName = user.email ?: request.email,
            accountStatus = user.accountStatus ?: "ACTIVE"
        )
        sessionManager.startSession(
            token = sessionData.accessToken,
            role = sessionData.role
        )
        return Result.success(sessionData)
    }

    override suspend fun registerCaregiver(request: RegisterCaregiverRequest): Result<String> {
        return try {
            val response = loginApi.register(request)
            val data = response.data
            val status = data?.accountStatus
            if (response.success == true && data?.role == "CAREGIVER" && !status.isNullOrBlank()) {
                Result.success(status)
            } else {
                Result.failure(IllegalStateException(response.message ?: "Phản hồi đăng ký không hợp lệ."))
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: HttpException) {
            val message = NetworkErrorMapper.readErrorResponse(error)?.message
                ?: NetworkErrorMapper.toMessage(error)
            Result.failure(IllegalStateException(message, error))
        } catch (error: IOException) {
            Result.failure(IllegalStateException(NetworkErrorMapper.toMessage(error), error))
        } catch (error: Exception) {
            Result.failure(IllegalStateException("Phản hồi đăng ký không hợp lệ.", error))
        }
    }
}
