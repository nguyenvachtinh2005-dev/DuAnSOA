package com.soa.homecare.caregiver.core.validation

import com.soa.homecare.caregiver.core.model.CredentialUploadItem
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

data class CredentialValidationResult(
    val titleError: String? = null,
    val issueDateError: String? = null,
    val expiryDateError: String? = null,
    val photoError: String? = null
) {
    val isValid: Boolean
        get() = titleError == null && issueDateError == null && expiryDateError == null && photoError == null
}

object CredentialValidator {
    private val isoFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT)

    fun validateDraft(
        title: String,
        documentType: String,
        issueDate: String,
        expiryDate: String,
        capturedPhotoUri: String?
    ): CredentialValidationResult {
        val titleError = if (title.trim().isEmpty()) {
            "Vui lòng nhập tên bằng cấp / chứng chỉ."
        } else {
            null
        }

        val parsedIssue = issueDate.trim().takeIf { it.isNotEmpty() }?.let { parseStrict(it) }
        val issueDateError = if (issueDate.trim().isNotEmpty() && parsedIssue == null) {
            "Ngày cấp không hợp lệ (YYYY-MM-DD)."
        } else {
            null
        }

        val isDegree = documentType.trim().uppercase() == "DEGREE"
        val effectiveExpiry = if (isDegree) "" else expiryDate.trim()
        val parsedExpiry = effectiveExpiry.takeIf { it.isNotEmpty() }?.let { parseStrict(it) }
        val expiryDateError = when {
            effectiveExpiry.isEmpty() -> null
            parsedExpiry == null -> "Ngày hết hạn không hợp lệ (YYYY-MM-DD)."
            parsedIssue != null && parsedExpiry.isBefore(parsedIssue) -> "Ngày hết hạn phải >= ngày cấp."
            else -> null
        }

        val photoError = if (capturedPhotoUri.isNullOrBlank()) {
            "Vui lòng chụp ảnh bằng cấp / chứng chỉ trước khi lưu."
        } else {
            null
        }

        return CredentialValidationResult(
            titleError = titleError,
            issueDateError = issueDateError,
            expiryDateError = expiryDateError,
            photoError = photoError
        )
    }

    private fun parseStrict(raw: String): LocalDate? = try {
        LocalDate.parse(raw, isoFormatter)
    } catch (_: DateTimeParseException) {
        null
    }
}

fun CredentialUploadItem.toSummaryLabel(): String {
    val cleanTitle = title.trim()
    val meta = listOfNotNull(
        documentType.takeIf { it.isNotBlank() },
        documentCode?.trim()?.takeIf { it.isNotEmpty() }?.let { "Mã: $it" },
        issuer?.trim()?.takeIf { it.isNotEmpty() },
        issueDate?.trim()?.takeIf { it.isNotEmpty() }?.let { "Cấp: $it" },
        expiryDate?.trim()?.takeIf { it.isNotEmpty() && documentType != "DEGREE" }?.let { "Hết hạn: $it" }
    ).joinToString(" • ")
    return if (meta.isEmpty()) cleanTitle else "$cleanTitle ($meta)"
}