package com.mumtaziawildan.mehrava.utils

/**
 * Pure Kotlin validation helpers for authentication forms.
 * Kept framework-free so it can be unit tested directly on the JVM.
 */
object AuthValidator {

    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )

    private val PHONE_REGEX = Regex("^(\\+?62|0)[0-9]{8,13}$")

    const val MIN_PASSWORD_LENGTH = 6

    data class ValidationResult(
        val isValid: Boolean,
        val errorMessage: String? = null
    )

    fun validateFullName(fullName: String): ValidationResult {
        val trimmed = fullName.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "Nama lengkap wajib diisi")
            trimmed.length < 2 -> ValidationResult(false, "Nama lengkap minimal 2 karakter")
            trimmed.length > 100 -> ValidationResult(false, "Nama lengkap maksimal 100 karakter")
            else -> ValidationResult(true)
        }
    }

    fun validateEmail(email: String): ValidationResult {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "Email wajib diisi")
            !EMAIL_REGEX.matches(trimmed) -> ValidationResult(false, "Format email tidak valid")
            else -> ValidationResult(true)
        }
    }

    fun validatePhone(phone: String): ValidationResult {
        val normalized = phone.trim().replace(" ", "").replace("-", "")
        return when {
            normalized.isEmpty() -> ValidationResult(false, "Nomor telepon wajib diisi")
            !PHONE_REGEX.matches(normalized) -> ValidationResult(
                false,
                "Nomor telepon tidak valid (contoh: 081234567890 atau +6281234567890)"
            )
            else -> ValidationResult(true)
        }
    }

    fun normalizePhone(phone: String): String {
        return phone.trim().replace(" ", "").replace("-", "")
    }

    fun validateLoginPassword(password: String): ValidationResult {
        return when {
            password.isEmpty() -> ValidationResult(false, "Kata sandi wajib diisi")
            else -> ValidationResult(true)
        }
    }

    fun validateRegisterPassword(password: String): ValidationResult {
        return when {
            password.isEmpty() -> ValidationResult(false, "Kata sandi wajib diisi")
            password.length < MIN_PASSWORD_LENGTH -> ValidationResult(
                false,
                "Kata sandi minimal $MIN_PASSWORD_LENGTH karakter"
            )
            password.all { it.isWhitespace() } -> ValidationResult(
                false,
                "Kata sandi tidak boleh hanya berisi spasi"
            )
            else -> ValidationResult(true)
        }
    }

    fun validateConfirmPassword(password: String, confirmPassword: String): ValidationResult {
        return when {
            confirmPassword.isEmpty() -> ValidationResult(false, "Konfirmasi kata sandi wajib diisi")
            password != confirmPassword -> ValidationResult(false, "Konfirmasi kata sandi tidak cocok")
            else -> ValidationResult(true)
        }
    }
}
