package com.soa.homecare.caregiver.core.validation

import android.util.Patterns
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

object InputValidators {

    object EmailFieldValidator {
        private const val MSG_REQUIRED = "Vui lòng nhập địa chỉ email."
        private const val MSG_INVALID_FORMAT = "Địa chỉ email không đúng định dạng."

        fun validateOnFocusLost(value: String, required: Boolean = false): String? {
            val trimmed = value.trim()
            if (trimmed.isEmpty()) {
                return if (required) MSG_REQUIRED else null
            }
            return if (Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
                null
            } else {
                MSG_INVALID_FORMAT
            }
        }

        fun validateOnSubmit(value: String, required: Boolean = true): String? {
            val trimmed = value.trim()
            if (trimmed.isEmpty()) {
                return if (required) MSG_REQUIRED else null
            }
            return if (Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
                null
            } else {
                MSG_INVALID_FORMAT
            }
        }
    }

    object PhoneFieldValidator {
        private const val MSG_REQUIRED = "Vui lòng nhập số điện thoại."
        private const val MSG_INVALID = "Số điện thoại phải gồm 10–11 chữ số và bắt đầu bằng số 0."

        fun filterDigitsOnly(input: String): String {
            return input.filter { it.isDigit() }
        }

        fun validateOnFocusLost(value: String, required: Boolean = false): String? {
            val digits = filterDigitsOnly(value.trim())
            if (digits.isEmpty()) {
                return if (required) MSG_REQUIRED else null
            }
            return if (digits.startsWith("0") && digits.length in 10..11) {
                null
            } else {
                MSG_INVALID
            }
        }

        fun validateOnSubmit(value: String, required: Boolean = false): String? {
            return validateOnFocusLost(value, required = required)
        }
    }

    object PasswordFieldValidator {
        private const val MIN_LENGTH = 8
        private const val MSG_REQUIRED = "Vui lòng nhập mật khẩu."
        private const val MSG_TOO_SHORT = "Mật khẩu phải có ít nhất $MIN_LENGTH ký tự."
        private const val MSG_CONFIRM_MISMATCH = "Mật khẩu xác nhận không khớp."

        fun validateOnFocusLost(value: String, required: Boolean = false): String? {
            if (value.isEmpty()) {
                return if (required) MSG_REQUIRED else null
            }
            return if (value.length < MIN_LENGTH) MSG_TOO_SHORT else null
        }

        fun validateOnSubmit(value: String, required: Boolean = true): String? {
            if (value.isEmpty()) {
                return if (required) MSG_REQUIRED else null
            }
            return if (value.length < MIN_LENGTH) MSG_TOO_SHORT else null
        }

        fun validateConfirmOnFocusLost(password: String, confirmPassword: String): String? {
            if (confirmPassword.isEmpty()) return null
            return if (password != confirmPassword) MSG_CONFIRM_MISMATCH else null
        }

        fun validateConfirmOnSubmit(password: String, confirmPassword: String): String? {
            return if (password != confirmPassword) MSG_CONFIRM_MISMATCH else null
        }
    }

    object DateFieldValidator {
        private const val MSG_REQUIRED = "Vui lòng chọn ngày."
        private const val MSG_FUTURE = "Ngày tháng không được lớn hơn ngày hiện tại."
        private const val MSG_INVALID = "Ngày tháng không hợp lệ (định dạng YYYY-MM-DD)."

        private val isoFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT)

        fun validate(
            value: String,
            required: Boolean = false,
            allowFutureDates: Boolean = true
        ): String? {
            val trimmed = value.trim()
            if (trimmed.isEmpty()) {
                return if (required) MSG_REQUIRED else null
            }
            return try {
                val date = LocalDate.parse(trimmed, isoFormatter)
                if (!allowFutureDates && date.isAfter(LocalDate.now())) {
                    MSG_FUTURE
                } else {
                    null
                }
            } catch (_: DateTimeParseException) {
                MSG_INVALID
            }
        }
    }
}