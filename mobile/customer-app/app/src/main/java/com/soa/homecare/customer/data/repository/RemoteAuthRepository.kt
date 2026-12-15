package com.soa.homecare.customer.data.repository

import com.soa.homecare.customer.core.model.AuthSessionData
import com.soa.homecare.customer.core.model.CreateProfileRequest
import com.soa.homecare.customer.core.model.LoginRequest
import com.soa.homecare.customer.core.model.RegisterCustomerRequest
import com.soa.homecare.customer.core.network.AuthApiService
import com.soa.homecare.customer.core.network.BackendLoginRequest
import com.soa.homecare.customer.core.network.NetworkErrorMapper
import com.soa.homecare.customer.core.session.SessionManager
import com.soa.homecare.customer.domain.repository.AuthRepository
import retrofit2.HttpException

class RemoteAuthRepository(
    private val apiService: AuthApiService,
    private val sessionManager: SessionManager
) : AuthRepository {

    private companion object {
        const val REQUIRED_ROLE = "CUSTOMER"
        const val INVALID_CREDENTIALS_MESSAGE = "Email hoặc mật khẩu không chính xác."
    }

    override suspend fun login(request: LoginRequest): Result<AuthSessionData> {
        return try {
            val cleanEmail = request.identifier.trim()
            val body = apiService.login(
                BackendLoginRequest(
                    email = cleanEmail,
                    password = request.password
                )
            )
            if (body.success == false) {
                return Result.failure(Exception(body.message?.trim()?.ifEmpty { null } ?: INVALID_CREDENTIALS_MESSAGE))
            }

            val session = body.data
                ?: return Result.failure(Exception(body.message?.trim()?.ifEmpty { null } ?: INVALID_CREDENTIALS_MESSAGE))

            val resolvedRole = session.role.orEmpty().trim().ifEmpty {
                session.user?.role.orEmpty().trim()
            }

            if (!resolvedRole.equals(REQUIRED_ROLE, ignoreCase = true)) {
                return Result.failure(Exception(INVALID_CREDENTIALS_MESSAGE))
            }

            saveSessionIfSupported(session, fallbackRole = REQUIRED_ROLE)
            Result.success(session)
        } catch (e: HttpException) {
            Result.failure(Exception(parseHttpError(e)))
        } catch (e: Exception) {
            Result.failure(Exception(NetworkErrorMapper.toMessage(e)))
        }
    }

    override suspend fun registerCustomer(request: RegisterCustomerRequest): Result<AuthSessionData> {
        return try {
            val cleanRequest = request.copy(
                fullName = request.fullName.trim(),
                email = request.email.trim(),
                phone = request.phone?.trim()?.ifEmpty { null },
                dateOfBirth = request.dateOfBirth?.trim()?.ifEmpty { null },
                role = REQUIRED_ROLE
            )
            val body = apiService.register(cleanRequest)
            if (body.success == false) {
                return Result.failure(Exception(body.message?.trim()?.ifEmpty { null } ?: "Đăng ký thất bại."))
            }

            val session = body.data
                ?: AuthSessionData(role = REQUIRED_ROLE, accountStatus = "ACTIVE")

            val createdUserId = session.userId ?: session.user?.id
            if (createdUserId != null && createdUserId > 0) {
                val profileRes = apiService.createProfile(
                    CreateProfileRequest(
                        userId = createdUserId,
                        fullName = cleanRequest.fullName,
                        phone = cleanRequest.phone,
                        dateOfBirth = cleanRequest.dateOfBirth,
                        gender = cleanRequest.gender
                    )
                )
                if (profileRes.success == false) {
                    return Result.failure(
                        Exception(profileRes.message?.trim()?.ifEmpty { null } ?: "Tạo hồ sơ cá nhân thất bại.")
                    )
                }
            }

            saveSessionIfSupported(session, fallbackRole = REQUIRED_ROLE)
            Result.success(session)
        } catch (e: HttpException) {
            Result.failure(Exception(parseHttpError(e)))
        } catch (e: Exception) {
            Result.failure(Exception(NetworkErrorMapper.toMessage(e)))
        }
    }

    private fun saveSessionIfSupported(session: AuthSessionData, fallbackRole: String) {
        val token = session.accessToken.orEmpty().trim()
        if (token.isEmpty()) return

        val resolvedRole = session.role.orEmpty().trim().ifEmpty {
            session.user?.role.orEmpty().trim().ifEmpty { fallbackRole }
        }
        sessionManager.startSession(
            token = token,
            role = resolvedRole
        )
    }

    private fun parseHttpError(e: HttpException): String {
        val raw = e.response()?.errorBody()?.string()
        if (!raw.isNullOrBlank()) {
            val match = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"").find(raw)
            if (match != null && match.groupValues[1].isNotBlank()) {
                return match.groupValues[1]
            }
        }
        return NetworkErrorMapper.toMessage(e)
    }
}