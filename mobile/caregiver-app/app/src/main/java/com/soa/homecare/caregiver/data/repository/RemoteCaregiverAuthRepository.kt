package com.soa.homecare.caregiver.data.repository

import android.content.Context
import com.soa.homecare.caregiver.core.media.MultipartUploadHelper
import com.soa.homecare.caregiver.core.model.AuthSessionData
import com.soa.homecare.caregiver.core.model.CreateAccountProfileRequest
import com.soa.homecare.caregiver.core.model.CreateCaregiverDocumentRequest
import com.soa.homecare.caregiver.core.model.CreateCaregiverProfileRequest
import com.soa.homecare.caregiver.core.model.LoginRequest
import com.soa.homecare.caregiver.core.model.RegisterAccountRequest
import com.soa.homecare.caregiver.core.model.RegisterCaregiverRequest
import com.soa.homecare.caregiver.core.network.AccountApiService
import com.soa.homecare.caregiver.core.network.AuthApiService
import com.soa.homecare.caregiver.core.network.CaregiverApiService
import com.soa.homecare.caregiver.core.network.NetworkErrorMapper
import com.soa.homecare.caregiver.core.session.SessionManager
import com.soa.homecare.caregiver.domain.repository.CaregiverAuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RemoteCaregiverAuthRepository(
    private val context: Context,
    private val authApi: AuthApiService,
    private val accountApi: AccountApiService,
    private val caregiverApi: CaregiverApiService,
    private val sessionManager: SessionManager
) : CaregiverAuthRepository {

    private val appContext = context.applicationContext

    override suspend fun login(request: LoginRequest): Result<AuthSessionData> =
        withContext(Dispatchers.IO) {
            try {
                val response = authApi.login(request)
                val body = response.body()
                if (!response.isSuccessful || body == null || body.success == false) {
                    val msg = body?.message?.takeIf { it.isNotBlank() }
                        ?: "Đăng nhập thất bại (HTTP ${response.code()})."
                    return@withContext Result.failure(IllegalStateException(msg))
                }

                val data = body.data
                val token = (data?.accessToken ?: data?.token)?.trim().orEmpty()
                if (token.isEmpty()) {
                    return@withContext Result.failure(IllegalStateException("Phản hồi thiếu accessToken."))
                }

                val role = (data?.role ?: data?.user?.role ?: "CAREGIVER").trim().uppercase()
                if (role != "CAREGIVER") {
                    return@withContext Result.failure(
                        IllegalStateException("Tài khoản không thuộc quyền người chăm sóc (CAREGIVER).")
                    )
                }

                sessionManager.startSession(token = token, role = role)

                Result.success(
                    AuthSessionData(
                        accessToken = token,
                        role = role,
                        displayName = data?.user?.fullName ?: data?.user?.email ?: request.identifier.trim(),
                        accountStatus = (data?.accountStatus ?: data?.user?.accountStatus ?: "ACTIVE").uppercase()
                    )
                )
            } catch (throwable: Throwable) {
                Result.failure(IllegalStateException(NetworkErrorMapper.toMessage(throwable)))
            }
        }

    override suspend fun registerCaregiver(request: RegisterCaregiverRequest): Result<AuthSessionData> =
        withContext(Dispatchers.IO) {
            try {
                // 1. Auth Service (qua API Gateway)
                val regRes = authApi.register(
                    RegisterAccountRequest(
                        email = request.email.trim(),
                        password = request.password,
                        role = "CAREGIVER"
                    )
                )
                val regBody = regRes.body()
                if (!regRes.isSuccessful || regBody == null || regBody.success == false) {
                    val msg = regBody?.message?.takeIf { it.isNotBlank() }
                        ?: "Đăng ký tài khoản thất bại (HTTP ${regRes.code()})."
                    return@withContext Result.failure(IllegalStateException(msg))
                }

                var token = (regBody.data?.accessToken ?: regBody.data?.token)?.trim().orEmpty()
                var userId = regBody.data?.user?.id

                if (token.isEmpty()) {
                    val loginSession = login(LoginRequest(request.email.trim(), request.password)).getOrElse {
                        return@withContext Result.failure(it)
                    }
                    token = loginSession.accessToken
                } else {
                    sessionManager.startSession(token = token, role = "CAREGIVER")
                }

                if (userId == null) {
                    userId = authApi.getMe().body()?.data?.id
                        ?: return@withContext Result.failure(IllegalStateException("Không lấy được userId sau đăng ký."))
                }

                // 2. Account Service (qua API Gateway)
                val accRes = accountApi.createProfile(
                    CreateAccountProfileRequest(
                        userId = userId,
                        fullName = request.fullName.trim(),
                        phone = request.phone?.trim()?.ifEmpty { null },
                        dateOfBirth = request.dateOfBirth?.trim()?.ifEmpty { null },
                        gender = request.gender
                    )
                )
                if (!accRes.isSuccessful || accRes.body()?.success == false) {
                    val msg = accRes.body()?.message ?: "Tạo hồ sơ tài khoản thất bại (HTTP ${accRes.code()})."
                    return@withContext Result.failure(IllegalStateException(msg))
                }

                // 3. Upload ảnh CCCD 2 mặt & ảnh bằng cấp/chứng chỉ lên Caregiver Service (qua API Gateway)
                val idCardFrontUrl = uploadPhoto(request.idCardFrontUri, label = "CCCD mặt trước")
                val idCardBackUrl = uploadPhoto(request.idCardBackUri, label = "CCCD mặt sau")
                val uploadedDocUrls = request.credentials.mapIndexed { idx, cred ->
                    uploadPhoto(cred.photoUriString, label = "giấy tờ #${idx + 1}")
                }

                val qualificationSummary = request.credentials
                    .map { it.title.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .joinToString("; ")
                    .take(255)
                    .ifEmpty { null }

                // 4. Tạo Caregiver Profile
                val profileRes = caregiverApi.createProfile(
                    CreateCaregiverProfileRequest(
                        introduction = request.introduction?.trim()?.ifEmpty { null },
                        qualification = qualificationSummary,
                        experienceYears = request.experienceYears,
                        licenseNumber = request.idCardNumber.trim().ifEmpty { null },
                        idCardFrontUrl = idCardFrontUrl,
                        idCardBackUrl = idCardBackUrl
                    )
                )
                val profileId = profileRes.body()?.data?.id
                if (!profileRes.isSuccessful || profileId == null) {
                    val msg = profileRes.body()?.message ?: "Tạo hồ sơ người chăm sóc thất bại (HTTP ${profileRes.code()})."
                    return@withContext Result.failure(IllegalStateException(msg))
                }

                // 5. Gửi từng bằng cấp / chứng chỉ
                request.credentials.forEachIndexed { index, cred ->
                    val docType = cred.documentType.trim().uppercase().ifEmpty { "CERTIFICATE" }
                    val effectiveExpiry = if (docType == "DEGREE") {
                        null
                    } else {
                        cred.expiryDate?.trim()?.ifEmpty { null }
                    }

                    val docRes = caregiverApi.addDocument(
                        profileId = profileId,
                        request = CreateCaregiverDocumentRequest(
                            documentType = docType,
                            documentName = cred.title.trim(),
                            documentCode = cred.documentCode?.trim()?.ifEmpty { null },
                            issuer = cred.issuer?.trim()?.ifEmpty { null },
                            issueDate = cred.issueDate?.trim()?.ifEmpty { null },
                            expiryDate = effectiveExpiry,
                            documentUrl = uploadedDocUrls[index]
                        )
                    )
                    if (!docRes.isSuccessful || docRes.body()?.success == false) {
                        val detail = docRes.body()?.message?.takeIf { it.isNotBlank() }
                            ?: "HTTP ${docRes.code()}"
                        val msg = "Đã tạo hồ sơ nhưng gửi giấy tờ '${cred.title}' (${index + 1}/${request.credentials.size}) thất bại: $detail"
                        return@withContext Result.failure(IllegalStateException(msg))
                    }
                }

                Result.success(
                    AuthSessionData(
                        accessToken = token,
                        role = "CAREGIVER",
                        displayName = request.fullName.trim(),
                        accountStatus = "PENDING"
                    )
                )
            } catch (throwable: Throwable) {
                Result.failure(IllegalStateException(NetworkErrorMapper.toMessage(throwable)))
            }
        }

    private suspend fun uploadPhoto(uriString: String, label: String): String {
        val (part, tempFile) = MultipartUploadHelper.buildImagePart(appContext, uriString)
        return try {
            val res = caregiverApi.uploadImage(part)
            val url = res.body()?.data?.url?.trim().orEmpty()
            if (!res.isSuccessful || url.isEmpty()) {
                val msg = res.body()?.message?.takeIf { it.isNotBlank() }
                    ?: "Upload $label thất bại (HTTP ${res.code()})."
                throw IllegalStateException(msg)
            }
            url
        } finally {
            tempFile.delete()
        }
    }
}