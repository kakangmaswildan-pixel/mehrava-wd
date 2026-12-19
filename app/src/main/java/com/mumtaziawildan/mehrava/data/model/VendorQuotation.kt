package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.roundToLong

@Keep
@IgnoreExtraProperties
data class VendorQuotation(
    val quotationId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val vendorId: String = "",
    val storeId: String = "",
    val storeName: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val eventDate: String = "",
    val eventLocation: String = "",
    val guestEstimate: Int = 0,
    val budgetEstimate: Double = 0.0,
    val clientRequirements: String = "",
    val quotedPrice: Double = 0.0,
    val quotedDpPercent: Int = 30,
    val vendorNotes: String = "",
    val status: String = STATUS_REQUESTED,
    val convertedBookingId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun quotedPriceRupiah(): Long = quotedPrice.roundToLong().coerceAtLeast(0L)

    companion object {
        const val STATUS_REQUESTED = "REQUESTED"
        const val STATUS_QUOTED = "QUOTED"
        const val STATUS_ACCEPTED = "ACCEPTED"
        const val STATUS_DECLINED = "DECLINED"
        const val STATUS_CONVERTED = "CONVERTED"

        fun canTransition(fromStatus: String, toStatus: String): Boolean {
            return when (fromStatus) {
                STATUS_REQUESTED -> toStatus == STATUS_QUOTED || toStatus == STATUS_DECLINED
                STATUS_QUOTED -> toStatus == STATUS_ACCEPTED || toStatus == STATUS_DECLINED || toStatus == STATUS_CONVERTED
                STATUS_ACCEPTED -> toStatus == STATUS_CONVERTED || toStatus == STATUS_DECLINED
                else -> false
            }
        }
    }
}
