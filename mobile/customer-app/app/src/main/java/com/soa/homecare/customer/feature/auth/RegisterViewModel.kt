package com.soa.homecare.customer.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soa.homecare.customer.core.model.RegisterCustomerRequest
import com.soa.homecare.customer.core.validation.InputValidators.DateFieldValidator
import com.soa.homecare.customer.core.validation.InputValidators.EmailFieldValidator
import com.soa.homecare.customer.core.validation.InputValidators.PasswordFieldValidator
import com.soa.homecare.customer.core.validation.InputValidators.PhoneFieldValidator
import com.soa.homecare.customer.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RegisterViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onFullNameChange(value: String) {
        _uiState.update {
            it.copy(
                fullName = value,
                fullNameError = null,
                errorMessage = null
            )
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update {
            it.copy(
                email = value,
                emailError = null,
                errorMessage = null
            )
        }
    }

    fun onEmailFocusLost() {
        _uiState.update { current ->
            current.copy(
                emailError = EmailFieldValidator.validateOnFocusLost(current.email, required = false)
            )
        }
    }

    fun onPhoneChange(value: String) {
        _uiState.update {
            it.copy(
                phone = PhoneFieldValidator.filterDigitsOnly(value),
                phoneError = null,
                errorMessage = null
            )
        }
    }

    fun onPhoneFocusLost() {
        _uiState.update { current ->
            current.copy(
                phoneError = PhoneFieldValidator.validateOnFocusLost(current.phone, required = false)
            )
        }
    }

    fun onDateOfBirthChange(value: String) {
        _uiState.update {
            it.copy(
                dateOfBirth = value,
                dateOfBirthError = DateFieldValidator.validate(
                    value = value,
                    required = false,
                    allowFutureDates = false
                ),
                errorMessage = null
            )
        }
    }

    fun onGenderSelect(gender: GenderOption?) {
        _uiState.update { it.copy(gender = gender, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                passwordError = null,
                confirmPasswordError = null,
                errorMessage = null
            )
        }
    }

    fun onPasswordFocusLost() {
        _uiState.update { current ->
            current.copy(
                passwordError = PasswordFieldValidator.validateOnFocusLost(current.password, required = false)
            )
        }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                confirmPassword = value,
                confirmPasswordError = null,
                errorMessage = null
            )
        }
    }

    fun onConfirmPasswordFocusLost() {
        _uiState.update { current ->
            current.copy(
                confirmPasswordError = PasswordFieldValidator.validateConfirmOnFocusLost(
                    password = current.password,
                    confirmPassword = current.confirmPassword
                )
            )
        }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onToggleConfirmPasswordVisibility() {
        _uiState.update { it.copy(isConfirmPasswordVisible = !it.isConfirmPasswordVisible) }
    }

    fun onConsumeRegisterSuccess() {
        _uiState.update { it.copy(isRegisterSuccess = false) }
    }

    fun onRegisterClick() {
        val current = _uiState.value
        val trimmedName = current.fullName.trim()
        val trimmedEmail = current.email.trim()
        val trimmedPhone = PhoneFieldValidator.filterDigitsOnly(current.phone.trim())

        val fullNameError = if (trimmedName.isEmpty()) "Vui lòng nhập họ và tên." else null
        val emailError = EmailFieldValidator.validateOnSubmit(trimmedEmail, required = true)
        val phoneError = PhoneFieldValidator.validateOnSubmit(trimmedPhone, required = false)
        val dobError = DateFieldValidator.validate(
            value = current.dateOfBirth,
            required = false,
            allowFutureDates = false
        )
        val passwordError = PasswordFieldValidator.validateOnSubmit(current.password, required = true)
        val confirmPasswordError = PasswordFieldValidator.validateConfirmOnSubmit(
            password = current.password,
            confirmPassword = current.confirmPassword
        )

        if (
            fullNameError != null ||
            emailError != null ||
            phoneError != null ||
            dobError != null ||
            passwordError != null ||
            confirmPasswordError != null
        ) {
            _uiState.update {
                it.copy(
                    fullNameError = fullNameError,
                    emailError = emailError,
                    phoneError = phoneError,
                    dateOfBirthError = dobError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmPasswordError,
                    errorMessage = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    fullNameError = null,
                    emailError = null,
                    phoneError = null,
                    dateOfBirthError = null,
                    passwordError = null,
                    confirmPasswordError = null,
                    errorMessage = null
                )
            }
            val result = authRepository.registerCustomer(
                RegisterCustomerRequest(
                    fullName = trimmedName,
                    email = trimmedEmail,
                    phone = trimmedPhone.ifEmpty { null },
                    dateOfBirth = current.dateOfBirth.trim().ifEmpty { null },
                    gender = current.gender?.apiValue,
                    password = current.password
                )
            )
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRegisterSuccess = true,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = throwable.message ?: "Không thể kết nối tới hệ thống, vui lòng thử lại."
                        )
                    }
                }
            )
        }
    }
}