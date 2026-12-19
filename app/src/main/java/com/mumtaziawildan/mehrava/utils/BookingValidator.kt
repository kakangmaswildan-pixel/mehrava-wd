package com.mumtaziawildan.mehrava.utils

/**
 * Pure Kotlin validation helpers for booking creation forms.
 */
object BookingValidator {

    const val MAX_LOCATION_LENGTH = 200
    const val MAX_NOTE_LENGTH = 1000

    data class ValidationResult(
        val isValid: Boolean,
        val errorMessage: String? = null
    )

    fun validateEventDate(eventDate: String): ValidationResult {
        val trimmed = eventDate.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "Tanggal acara wajib dipilih")
            trimmed.length > 60 -> ValidationResult(false, "Format tanggal acara terlalu panjang")
            else -> ValidationResult(true)
        }
    }

    fun validateEventLocation(eventLocation: String): ValidationResult {
        val trimmed = eventLocation.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "Lokasi acara wajib diisi")
            trimmed.length > MAX_LOCATION_LENGTH -> ValidationResult(
                false,
                "Lokasi acara maksimal $MAX_LOCATION_LENGTH karakter"
            )
            else -> ValidationResult(true)
        }
    }

    fun validateNote(note: String): ValidationResult {
        val trimmed = note.trim()
        return when {
            trimmed.length > MAX_NOTE_LENGTH -> ValidationResult(
                false,
                "Catatan maksimal $MAX_NOTE_LENGTH karakter"
            )
            else -> ValidationResult(true)
        }
    }

    fun validateParticipants(clientId: String, vendorId: String, serviceId: String): ValidationResult {
        return when {
            clientId.isBlank() -> ValidationResult(false, "Sesi pengguna tidak valid. Silakan masuk ulang.")
            serviceId.isBlank() || vendorId.isBlank() -> ValidationResult(false, "Data layanan tidak lengkap.")
            clientId == vendorId -> ValidationResult(false, "Anda tidak dapat memesan layanan milik Anda sendiri.")
            else -> ValidationResult(true)
        }
    }
}
