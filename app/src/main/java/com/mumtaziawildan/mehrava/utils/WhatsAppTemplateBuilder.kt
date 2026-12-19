package com.mumtaziawildan.mehrava.utils

object WhatsAppTemplateBuilder {

    fun build(data: WhatsAppTemplateData): String {
        val dateText = data.eventDate.ifBlank { "[Tanggal belum ditentukan]" }
        val locationText = data.eventLocation.ifBlank { "[Lokasi belum ditentukan]" }
        val priceText = if (data.packagePrice > 0) {
            " (${CurrencyUtils.formatRupiah(data.packagePrice)})"
        } else ""

        return """
            Halo ${data.vendorName}, saya menemukan layanan Anda melalui aplikasi Mehrava.

            Saya tertarik dengan paket:
            ${data.packageName}$priceText

            Detail Acara:
            • Tanggal: $dateText
            • Lokasi: $locationText

            Apakah paket tersebut masih tersedia pada tanggal tersebut? Saya ingin mengetahui informasi lebih lanjut mengenai rincian fasilitas dan prosedur pemesanannya.

            Terima kasih.
        """.trimIndent()
    }
}
