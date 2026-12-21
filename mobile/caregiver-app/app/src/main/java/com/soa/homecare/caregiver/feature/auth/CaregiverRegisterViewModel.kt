package com.soa.homecare.caregiver.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soa.homecare.caregiver.core.model.CredentialUploadItem
import com.soa.homecare.caregiver.core.model.RegisterCaregiverRequest
import com.soa.homecare.caregiver.core.validation.InputValidators
import com.soa.homecare.caregiver.domain.repository.CaregiverAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeParseException

class CaregiverRegisterViewModel(
    private val repository: CaregiverAuthRepository
) : ViewModel() {

    private var nextCredentialId = 1L

    private val _uiState = MutableStateFlow(CaregiverRegisterUiState())
    val uiState: StateFlow<CaregiverRegisterUiState> = _uiState.asStateFlow()

    fun onFullNameChange(v: String) = _uiState.update { it.copy(fullName = v, fullNameError = null, errorMessage = null) }
    fun onEmailChange(v: String) = _uiState.update { it.copy(email = v, emailError = null, errorMessage = null) }
    fun onPhoneChange(v: String) = _uiState.update {
        it.copy(phone = InputValidators.PhoneFieldValidator.filterDigitsOnly(v), phoneError = null, errorMessage = null)
    }
    fun onDateOfBirthChange(v: String) = _uiState.update { it.copy(dateOfBirth = v, dateOfBirthError = null, errorMessage = null) }
    fun onGenderSelect(v: GenderOption?) = _uiState.update { it.copy(gender = v, errorMessage = null) }
    fun onExperienceYearsChange(v: String) = _uiState.update { it.copy(experienceYears = v.filter { ch -> ch.isDigit() }, errorMessage = null) }
    fun onIntroductionChange(v: String) = _uiState.update { it.copy(introduction = v, errorMessage = null) }

    fun onIdCardNumberChange(v: String) = _uiState.update {
        it.copy(
            idCardNumber = v.filter { ch -> ch.isDigit() }.take(12),
            idCardNumberError = null,
            errorMessage = null
        )
    }

    fun onPrepareIdCardCamera(side: IdCardSide, uriString: String) = _uiState.update {
        it.copy(
            pendingIdCardSide = side,
            pendingIdCardUri = uriString,
            idCardFrontError = if (side == IdCardSide.FRONT) null else it.idCardFrontError,
            idCardBackError = if (side == IdCardSide.BACK) null else it.idCardBackError,
            errorMessage = null
        )
    }

    fun onIdCardCameraResult(success: Boolean) {
        _uiState.update { state ->
            val side = state.pendingIdCardSide
            val uri = state.pendingIdCardUri
            if (success && side != null && !uri.isNullOrBlank()) {
                state.copy(
                    idCardFrontUri = if (side == IdCardSide.FRONT) uri else state.idCardFrontUri,
                    idCardBackUri = if (side == IdCardSide.BACK) uri else state.idCardBackUri,
                    idCardFrontError = if (side == IdCardSide.FRONT) null else state.idCardFrontError,
                    idCardBackError = if (side == IdCardSide.BACK) null else state.idCardBackError,
                    pendingIdCardSide = null,
                    pendingIdCardUri = null,
                    errorMessage = null
                )
            } else {
                state.copy(
                    idCardFrontError = if (side == IdCardSide.FRONT) "Chưa chụp được CCCD mặt trước." else state.idCardFrontError,
                    idCardBackError = if (side == IdCardSide.BACK) "Chưa chụp được CCCD mặt sau." else state.idCardBackError,
                    pendingIdCardSide = null,
                    pendingIdCardUri = null,
                    errorMessage = "Chưa chụp được ảnh căn cước."
                )
            }
        }
    }

    fun onPasswordChange(v: String) = _uiState.update {
        it.copy(
            password = v,
            passwordError = null,
            confirmPasswordError = if (it.confirmPassword.isNotEmpty() && v == it.confirmPassword) null else it.confirmPasswordError,
            errorMessage = null
        )
    }
    fun onConfirmPasswordChange(v: String) = _uiState.update { it.copy(confirmPassword = v, confirmPasswordError = null, errorMessage = null) }

    fun onEmailFocusLost() = _uiState.update { it.copy(emailError = InputValidators.EmailFieldValidator.validateOnFocusLost(it.email, required = true)) }
    fun onPhoneFocusLost() = _uiState.update { it.copy(phoneError = InputValidators.PhoneFieldValidator.validateOnFocusLost(it.phone, required = false)) }
    fun onDateOfBirthFocusLost() = _uiState.update {
        it.copy(dateOfBirthError = InputValidators.DateFieldValidator.validate(it.dateOfBirth, required = false, allowFutureDates = false))
    }
    fun onPasswordFocusLost() = _uiState.update { it.copy(passwordError = InputValidators.PasswordFieldValidator.validateOnFocusLost(it.password, required = true)) }
    fun onConfirmPasswordFocusLost() = _uiState.update {
        it.copy(confirmPasswordError = InputValidators.PasswordFieldValidator.validateConfirmOnFocusLost(it.password, it.confirmPassword))
    }

    fun togglePasswordVisibility() = _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    fun toggleConfirmPasswordVisibility() = _uiState.update { it.copy(isConfirmPasswordVisible = !it.isConfirmPasswordVisible) }
    fun consumeRegisterSuccess() = _uiState.update { it.copy(isRegisterSuccess = false) }

    fun onCredentialTitleChange(v: String) = _uiState.update {
        it.copy(currentCredential = it.currentCredential.copy(title = v, titleError = null), errorMessage = null)
    }
    fun onCredentialTypeSelect(type: CredentialTypeOption) = _uiState.update { state ->
        val draft = state.currentCredential
        state.copy(
            currentCredential = draft.copy(
                documentType = type,
                expiryDate = if (type.hasExpiry) draft.expiryDate else "",
                expiryDateError = if (type.hasExpiry) draft.expiryDateError else null
            ),
            errorMessage = null
        )
    }
    fun onCredentialCodeChange(v: String) = _uiState.update {
        it.copy(currentCredential = it.currentCredential.copy(documentCode = v), errorMessage = null)
    }
    fun onCredentialIssuerChange(v: String) = _uiState.update {
        it.copy(currentCredential = it.currentCredential.copy(issuer = v), errorMessage = null)
    }
    fun onCredentialIssueDateChange(v: String) = _uiState.update {
        it.copy(currentCredential = it.currentCredential.copy(issueDate = v, issueDateError = null), errorMessage = null)
    }
    fun onCredentialExpiryDateChange(v: String) = _uiState.update {
        it.copy(currentCredential = it.currentCredential.copy(expiryDate = v, expiryDateError = null), errorMessage = null)
    }

    fun onEditCredential(credentialId: Long) {
        _uiState.update { state ->
            val target = state.credentials.firstOrNull { it.id == credentialId } ?: return@update state
            state.copy(
                currentCredential = CredentialDraft(
                    editingId = target.id,
                    title = target.title,
                    documentType = target.documentType,
                    documentCode = target.documentCode,
                    issuer = target.issuer,
                    issueDate = target.issueDate,
                    expiryDate = if (target.documentType.hasExpiry) target.expiryDate else "",
                    capturedPhotoUri = target.photoUriString
                ),
                errorMessage = null
            )
        }
    }

    fun onRemoveCredential(credentialId: Long) {
        _uiState.update { state ->
            val updatedList = state.credentials.filterNot { it.id == credentialId }
            val resetDraft = if (state.currentCredential.editingId == credentialId) CredentialDraft() else state.currentCredential
            state.copy(credentials = updatedList, currentCredential = resetDraft, errorMessage = null)
        }
    }

    fun saveCurrentCredentialDraft(): Boolean {
        val state = _uiState.value
        val draft = state.currentCredential

        val titleError = if (draft.title.trim().isEmpty()) "Vui lòng nhập tên bằng cấp / chứng chỉ." else null
        val photoError = if (draft.capturedPhotoUri.isNullOrBlank()) "Vui lòng chụp ảnh bằng cấp / chứng chỉ." else null

        val issueParsed = draft.issueDate.trim().takeIf { it.isNotEmpty() }?.let { parseIsoDateOrNull(it) }
        val issueDateError = if (draft.issueDate.trim().isNotEmpty() && issueParsed == null) {
            "Ngày cấp không hợp lệ (YYYY-MM-DD)."
        } else null

        val effectiveExpiry = if (draft.documentType.hasExpiry) draft.expiryDate.trim() else ""
        val expiryParsed = effectiveExpiry.takeIf { it.isNotEmpty() }?.let { parseIsoDateOrNull(it) }
        val expiryDateError = when {
            effectiveExpiry.isEmpty() -> null
            expiryParsed == null -> "Ngày hết hạn không hợp lệ (YYYY-MM-DD)."
            issueParsed != null && expiryParsed.isBefore(issueParsed) -> "Ngày hết hạn phải >= ngày cấp."
            else -> null
        }

        if (titleError != null || photoError != null || issueDateError != null || expiryDateError != null) {
            _uiState.update {
                it.copy(
                    currentCredential = draft.copy(
                        titleError = titleError,
                        issueDateError = issueDateError,
                        expiryDateError = expiryDateError,
                        photoError = photoError
                    ),
                    errorMessage = "Vui lòng kiểm tra lại thông tin bằng cấp / chứng chỉ."
                )
            }
            return false
        }

        val itemId = draft.editingId ?: nextCredentialId++
        val saved = AddedCredential(
            id = itemId,
            title = draft.title.trim(),
            documentType = draft.documentType,
            documentCode = draft.documentCode.trim(),
            issuer = draft.issuer.trim(),
            issueDate = draft.issueDate.trim(),
            expiryDate = effectiveExpiry,
            photoUriString = draft.capturedPhotoUri.orEmpty()
        )

        val updated = if (draft.editingId != null) {
            state.credentials.map { if (it.id == draft.editingId) saved else it }
        } else {
            state.credentials + saved
        }

        _uiState.update { it.copy(credentials = updated, currentCredential = CredentialDraft(), errorMessage = null) }
        return true
    }

    fun onPrepareCameraUri(uriString: String) = _uiState.update {
        it.copy(currentCredential = it.currentCredential.copy(pendingCameraUri = uriString, photoError = null), errorMessage = null)
    }

    fun onCameraResult(success: Boolean) {
        _uiState.update { state ->
            val pending = state.currentCredential.pendingCameraUri
            if (success && !pending.isNullOrBlank()) {
                state.copy(
                    currentCredential = state.currentCredential.copy(
                        capturedPhotoUri = pending,
                        pendingCameraUri = null,
                        photoError = null
                    ),
                    errorMessage = null
                )
            } else {
                state.copy(
                    currentCredential = state.currentCredential.copy(
                        pendingCameraUri = null,
                        photoError = "Chưa chụp được hình bằng cấp/chứng chỉ."
                    ),
                    errorMessage = "Chưa chụp được hình bằng cấp/chứng chỉ."
                )
            }
        }
    }

    fun onAddCredentialAction(isOnCredentialScreen: Boolean): Boolean {
        if (!isOnCredentialScreen) {
            _uiState.update { it.copy(currentCredential = CredentialDraft(), errorMessage = null) }
            return true
        }
        return saveCurrentCredentialDraft()
    }

    fun onCancelProfile() {
        _uiState.value = CaregiverRegisterUiState()
    }

    fun onCancelAllCredentials() {
        _uiState.update { it.copy(credentials = emptyList(), currentCredential = CredentialDraft(), errorMessage = null) }
    }

    fun submitRegister(isOnCredentialScreen: Boolean) {
        if (isOnCredentialScreen) {
            val draft = _uiState.value.currentCredential
            val hasInput = draft.title.isNotBlank() || draft.documentCode.isNotBlank() ||
                    draft.issuer.isNotBlank() || draft.issueDate.isNotBlank() ||
                    draft.expiryDate.isNotBlank() || !draft.capturedPhotoUri.isNullOrBlank()
            if (hasInput && !saveCurrentCredentialDraft()) return
        }

        val s = _uiState.value
        val name = s.fullName.trim()
        val mail = s.email.trim()
        val cccd = s.idCardNumber.trim()
        val exp = s.experienceYears.toIntOrNull() ?: 0

        val fullNameError = if (name.isEmpty()) "Vui lòng nhập họ và tên." else null
        val emailError = InputValidators.EmailFieldValidator.validateOnSubmit(s.email, required = true)
        val phoneError = InputValidators.PhoneFieldValidator.validateOnSubmit(s.phone, required = false)
        val dateOfBirthError = InputValidators.DateFieldValidator.validate(s.dateOfBirth, required = false, allowFutureDates = false)
        val idCardNumberError = if (cccd.length !in 9..12) "Vui lòng nhập số căn cước (9–12 chữ số)." else null
        val idCardFrontError = if (s.idCardFrontUri.isNullOrBlank()) "Bắt buộc chụp ảnh CCCD mặt trước." else null
        val idCardBackError = if (s.idCardBackUri.isNullOrBlank()) "Bắt buộc chụp ảnh CCCD mặt sau." else null
        val passwordError = InputValidators.PasswordFieldValidator.validateOnSubmit(s.password, required = true)
        val confirmPasswordError = InputValidators.PasswordFieldValidator.validateConfirmOnSubmit(s.password, s.confirmPassword)

        if (
            fullNameError != null || emailError != null || phoneError != null ||
            dateOfBirthError != null || idCardNumberError != null ||
            idCardFrontError != null || idCardBackError != null ||
            passwordError != null || confirmPasswordError != null
        ) {
            _uiState.update {
                it.copy(
                    fullNameError = fullNameError,
                    emailError = emailError,
                    phoneError = phoneError,
                    dateOfBirthError = dateOfBirthError,
                    idCardNumberError = idCardNumberError,
                    idCardFrontError = idCardFrontError,
                    idCardBackError = idCardBackError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmPasswordError,
                    errorMessage = "Vui lòng kiểm tra lại thông tin bắt buộc và căn cước."
                )
            }
            return
        }

        val payloadCredentials = s.credentials.map { item ->
            CredentialUploadItem(
                title = item.title,
                documentType = item.documentType.apiValue,
                documentCode = item.documentCode.ifBlank { null },
                issuer = item.issuer.ifBlank { null },
                issueDate = item.issueDate.ifBlank { null },
                expiryDate = if (item.documentType.hasExpiry) item.expiryDate.ifBlank { null } else null,
                photoUriString = item.photoUriString
            )
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.registerCaregiver(
                RegisterCaregiverRequest(
                    fullName = name,
                    email = mail,
                    phone = s.phone.trim().ifBlank { null },
                    dateOfBirth = s.dateOfBirth.trim().ifBlank { null },
                    gender = s.gender?.apiValue,
                    experienceYears = exp.coerceAtLeast(0),
                    introduction = s.introduction.trim().ifBlank { null },
                    idCardNumber = cccd,
                    idCardFrontUri = s.idCardFrontUri.orEmpty(),
                    idCardBackUri = s.idCardBackUri.orEmpty(),
                    credentials = payloadCredentials,
                    password = s.password
                )
            ).fold(
                onSuccess = { _uiState.update { it.copy(isLoading = false, isRegisterSuccess = true) } },
                onFailure = { err -> _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: "Đăng ký thất bại.") } }
            )
        }
    }

    private fun parseIsoDateOrNull(raw: String): LocalDate? = try {
        LocalDate.parse(raw)
    } catch (_: DateTimeParseException) {
        null
    }
}