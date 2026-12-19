package com.mumtaziawildan.mehrava.utils

/**
 * Validation helpers for initial Vendor onboarding and professional Store creation/editing.
 */
object VendorStoreValidator {

    data class ValidationResult(
        val isValid: Boolean,
        val errorMessage: String? = null
    )

    fun validateBusinessName(name: String): ValidationResult {
        val trimmed = name.trim()
        return when {
            trimmed.length < 3 -> ValidationResult(false, "Nama usaha / brand minimal 3 karakter")
            trimmed.length > 100 -> ValidationResult(false, "Nama usaha maksimal 100 karakter")
            else -> ValidationResult(true)
        }
    }

    fun validateOwnerTitle(name: String): ValidationResult {
        val trimmed = name.trim()
        return when {
            trimmed.length < 2 -> ValidationResult(false, "Nama penanggung jawab wajib diisi")
            trimmed.length > 100 -> ValidationResult(false, "Nama maksimal 100 karakter")
            else -> ValidationResult(true)
        }
    }

    fun validateContactPhone(phone: String): ValidationResult {
        val res = AuthValidator.validatePhone(phone)
        return ValidationResult(res.isValid, res.errorMessage)
    }

    fun validateCity(city: String): ValidationResult {
        val trimmed = city.trim()
        return when {
            trimmed.length < 3 -> ValidationResult(false, "Kota / wilayah operasional wajib diisi")
            trimmed.length > 120 -> ValidationResult(false, "Wilayah maksimal 120 karakter")
            else -> ValidationResult(true)
        }
    }

    fun validateBio(bio: String): ValidationResult {
        val trimmed = bio.trim()
        return when {
            trimmed.length < 15 -> ValidationResult(false, "Ceritakan profil singkat usaha minimal 15 karakter")
            trimmed.length > 1500 -> ValidationResult(false, "Profil usaha maksimal 1500 karakter")
            else -> ValidationResult(true)
        }
    }

    fun validateYearsExperience(raw: String): ValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ValidationResult(true)
        val parsed = trimmed.toIntOrNull()
            ?: return ValidationResult(false, "Masukkan angka pengalaman tahun yang valid")
        return when {
            parsed < 0 || parsed > 80 -> ValidationResult(false, "Pengalaman harus antara 0 hingga 80 tahun")
            else -> ValidationResult(true)
        }
    }

    fun validateStoreName(name: String): ValidationResult {
        val trimmed = name.trim()
        return when {
            trimmed.length < 3 -> ValidationResult(false, "Nama toko minimal 3 karakter")
            trimmed.length > 120 -> ValidationResult(false, "Nama toko maksimal 120 karakter")
            else -> ValidationResult(true)
        }
    }

    fun validateStoreCategory(category: String): ValidationResult {
        return if (category.trim().isEmpty()) {
            ValidationResult(false, "Pilih kategori utama toko")
        } else {
            ValidationResult(true)
        }
    }

    fun validateStoreDescription(description: String): ValidationResult {
        val trimmed = description.trim()
        return when {
            trimmed.length < 20 -> ValidationResult(false, "Deskripsi toko minimal 20 karakter agar informatif")
            trimmed.length > 2500 -> ValidationResult(false, "Deskripsi toko maksimal 2500 karakter")
            else -> ValidationResult(true)
        }
    }

    fun validateStoreAddress(address: String): ValidationResult {
        val trimmed = address.trim()
        return when {
            trimmed.length < 5 -> ValidationResult(false, "Alamat lengkap toko wajib diisi")
            trimmed.length > 250 -> ValidationResult(false, "Alamat maksimal 250 karakter")
            else -> ValidationResult(true)
        }
    }

    fun validateOperatingHours(hours: String): ValidationResult {
        return if (hours.trim().length < 3) {
            ValidationResult(false, "Jam operasional wajib diisi")
        } else {
            ValidationResult(true)
        }
    }

    fun validateEstablishedYear(raw: String, currentYear: Int = 2026): ValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ValidationResult(true)
        val parsed = trimmed.toIntOrNull()
            ?: return ValidationResult(false, "Format tahun berdiri tidak valid")
        return when {
            parsed < 1950 || parsed > currentYear -> ValidationResult(
                false,
                "Tahun berdiri harus antara 1950 dan $currentYear"
            )
            else -> ValidationResult(true)
        }
    }

    fun validateLeadDays(raw: String): ValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ValidationResult(true)
        val parsed = trimmed.toIntOrNull()
            ?: return ValidationResult(false, "Masukkan jumlah hari yang valid")
        return when {
            parsed < 1 || parsed > 365 -> ValidationResult(false, "Minimal pemesanan antara 1 hingga 365 hari")
            else -> ValidationResult(true)
        }
    }

    fun validatePromoHeadline(headline: String, hasPromoExtras: Boolean): ValidationResult {
        val trimmed = headline.trim()
        return when {
            hasPromoExtras && trimmed.length < 5 -> ValidationResult(
                false,
                "Isi judul promosi minimal 5 karakter jika menambahkan banner atau detail promo"
            )
            trimmed.length > 120 -> ValidationResult(false, "Judul promosi maksimal 120 karakter")
            else -> ValidationResult(true)
        }
    }
}
