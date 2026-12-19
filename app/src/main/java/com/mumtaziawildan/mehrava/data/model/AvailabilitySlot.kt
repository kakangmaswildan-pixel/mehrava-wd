package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class AvailabilitySlot(
    val availabilityId: String = "",
    val storeId: String = "",
    val vendorId: String = "",
    val serviceId: String = "",
    val date: String = "", // yyyy-MM-dd
    val status: String = STATUS_UNAVAILABLE, // AVAILABLE, UNAVAILABLE, PENDING, BOOKED
    val bookingId: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val STATUS_AVAILABLE = "AVAILABLE"
        const val STATUS_UNAVAILABLE = "UNAVAILABLE"
        const val STATUS_PENDING = "PENDING"
        const val STATUS_BOOKED = "BOOKED"

        /**
         * Deterministic document ID guaranteeing at most one availability slot per store/vendor and date.
         */
        fun buildSlotId(storeId: String, vendorId: String, date: String): String {
            val scopeKey = storeId.ifBlank { vendorId }.trim()
            val safeDate = date.trim().replace(Regex("[^A-Za-z0-9-]"), "_")
            return "${scopeKey}_$safeDate"
        }
    }
}
