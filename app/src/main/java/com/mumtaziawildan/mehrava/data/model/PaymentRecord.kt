package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.roundToLong

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    val paymentId: String = "",
    val bookingId: String = "",
    val storeId: String = "",
    val clientId: String = "",
    val vendorId: String = "",
    val paymentType: String = TYPE_DP, // DP or FINAL
    val amount: Double = 0.0,
    val referenceNumber: String = "",
    val proofUrl: String = "",
    val verificationStatus: String = VERIFY_PENDING, // PENDING, VERIFIED, REJECTED
    val verifiedBy: String = "",
    val rejectionReason: String = "",
    val note: String = "",
    val submittedAt: Long = System.currentTimeMillis(),
    val verifiedAt: Long = 0L
) {
    fun amountRupiah(): Long = amount.roundToLong().coerceAtLeast(0L)

    companion object {
        const val TYPE_DP = "DP"
        const val TYPE_FINAL = "FINAL"
        const val VERIFY_PENDING = "PENDING"
        const val VERIFY_VERIFIED = "VERIFIED"
        const val VERIFY_REJECTED = "REJECTED"
    }
}
