package com.mumtaziawildan.mehrava.utils

object QuotationValidator {

    fun validateRequest(
        clientId: String,
        vendorId: String,
        storeId: String,
        eventDate: String,
        eventLocation: String,
        guestEstimate: Int,
        budgetEstimate: Double,
        requirements: String
    ): AuthValidator.ValidationResult {
        if (clientId.isBlank() || vendorId.isBlank() || storeId.isBlank()) {
            return AuthValidator.ValidationResult(false, "Informasi vendor tidak lengkap.")
        }
        if (clientId == vendorId) {
            return AuthValidator.ValidationResult(false, "Anda tidak dapat meminta penawaran ke toko milik sendiri.")
        }
        if (eventDate.trim().isEmpty()) {
            return AuthValidator.ValidationResult(false, "Tanggal acara wajib dipilih.")
        }
        if (eventLocation.trim().isEmpty()) {
            return AuthValidator.ValidationResult(false, "Lokasi atau kota acara wajib diisi.")
        }
        if (guestEstimate < 0) {
            return AuthValidator.ValidationResult(false, "Perkiraan jumlah tamu tidak boleh negatif.")
        }
        if (budgetEstimate < 0.0) {
            return AuthValidator.ValidationResult(false, "Estimasi anggaran tidak boleh negatif.")
        }
        val cleanReq = requirements.trim()
        if (cleanReq.isEmpty()) {
            return AuthValidator.ValidationResult(false, "Jelaskan kebutuhan acara Anda terlebih dahulu.")
        }
        if (cleanReq.length > 1500) {
            return AuthValidator.ValidationResult(false, "Catatan kebutuhan maksimal 1500 karakter.")
        }
        return AuthValidator.ValidationResult(true)
    }

    fun validateVendorQuote(
        quotedPrice: Double,
        quotedDpPercent: Int,
        vendorNotes: String
    ): AuthValidator.ValidationResult {
        if (quotedPrice <= 0.0) {
            return AuthValidator.ValidationResult(false, "Harga penawaran harus lebih dari Rp 0.")
        }
        if (quotedDpPercent !in 1..100) {
            return AuthValidator.ValidationResult(false, "Persentase DP harus antara 1% hingga 100%.")
        }
        if (vendorNotes.trim().length > 1500) {
            return AuthValidator.ValidationResult(false, "Rincian penawaran maksimal 1500 karakter.")
        }
        return AuthValidator.ValidationResult(true)
    }
}
