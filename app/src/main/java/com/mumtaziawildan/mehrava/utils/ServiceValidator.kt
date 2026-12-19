package com.mumtaziawildan.mehrava.utils

/**
 * Pure Kotlin validation helpers for service CRUD forms.
 */
object ServiceValidator {

    const val MAX_PRICE = 10_000_000_000.0
    const val MAX_NAME_LENGTH = 120
    const val MAX_LOCATION_LENGTH = 200
    const val MAX_DESCRIPTION_LENGTH = 3000

    data class ValidationResult(
        val isValid: Boolean,
        val errorMessage: String? = null
    )

    fun validateName(name: String): ValidationResult {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "Nama layanan wajib diisi")
            trimmed.length > MAX_NAME_LENGTH -> ValidationResult(
                false,
                "Nama layanan maksimal $MAX_NAME_LENGTH karakter"
            )
            else -> ValidationResult(true)
        }
    }

    fun validateCategory(category: String): ValidationResult {
        val trimmed = category.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "Kategori layanan wajib dipilih")
            else -> ValidationResult(true)
        }
    }

    fun validatePrice(priceInput: String): ValidationResult {
        val trimmed = priceInput.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(false, "Harga wajib diisi")
        }
        val parsed = trimmed.toDoubleOrNull()
            ?: return ValidationResult(false, "Format harga tidak valid")
        return when {
            parsed <= 0.0 -> ValidationResult(false, "Harga harus lebih dari Rp 0")
            parsed > MAX_PRICE -> ValidationResult(false, "Harga melebihi batas maksimum")
            else -> ValidationResult(true)
        }
    }

    fun validateLocation(location: String): ValidationResult {
        val trimmed = location.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "Lokasi layanan wajib diisi")
            trimmed.length > MAX_LOCATION_LENGTH -> ValidationResult(
                false,
                "Lokasi maksimal $MAX_LOCATION_LENGTH karakter"
            )
            else -> ValidationResult(true)
        }
    }

    fun validateDescription(description: String): ValidationResult {
        val trimmed = description.trim()
        return when {
            trimmed.length > MAX_DESCRIPTION_LENGTH -> ValidationResult(
                false,
                "Deskripsi maksimal $MAX_DESCRIPTION_LENGTH karakter"
            )
            else -> ValidationResult(true)
        }
    }

    fun validateDetailedDescription(description: String): ValidationResult {
        val trimmed = description.trim()
        return when {
            trimmed.length < 15 -> ValidationResult(false, "Deskripsi layanan minimal 15 karakter agar informatif")
            trimmed.length > MAX_DESCRIPTION_LENGTH -> ValidationResult(
                false,
                "Deskripsi maksimal $MAX_DESCRIPTION_LENGTH karakter"
            )
            else -> ValidationResult(true)
        }
    }

    fun validateDpPercent(raw: String): ValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ValidationResult(true)
        val parsed = trimmed.toIntOrNull()
            ?: return ValidationResult(false, "DP harus berupa angka")
        return when {
            parsed < 10 || parsed > 100 -> ValidationResult(false, "DP harus antara 10% hingga 100%")
            else -> ValidationResult(true)
        }
    }

    fun validateLeadDays(raw: String): ValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ValidationResult(true)
        val parsed = trimmed.toIntOrNull()
            ?: return ValidationResult(false, "Minimal hari tidak valid")
        return when {
            parsed < 1 || parsed > 365 -> ValidationResult(false, "Minimal pemesanan antara 1 hingga 365 hari")
            else -> ValidationResult(true)
        }
    }
}
