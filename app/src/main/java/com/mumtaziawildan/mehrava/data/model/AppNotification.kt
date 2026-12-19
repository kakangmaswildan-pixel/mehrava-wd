package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

@Keep
@IgnoreExtraProperties
data class AppNotification(
    val notificationId: String = "",
    val userId: String = "",
    val category: String = CAT_BOOKING, // BOOKING, PAYMENT, TRANSACTION, REVIEW, STORE, SYSTEM
    val title: String = "",
    val body: String = "",
    val targetType: String = "",
    val targetId: String = "",
    @get:PropertyName("isRead")
    @set:PropertyName("isRead")
    var isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val CAT_BOOKING = "BOOKING"
        const val CAT_PAYMENT = "PAYMENT"
        const val CAT_TRANSACTION = "TRANSACTION"
        const val CAT_REVIEW = "REVIEW"
        const val CAT_STORE = "STORE"
        const val CAT_SYSTEM = "SYSTEM"
        const val CAT_QUOTATION = "QUOTATION"

        const val TARGET_BOOKING = "BOOKING"
        const val TARGET_QUOTATION = "QUOTATION"
        const val TARGET_STORE = "STORE"
    }
}
