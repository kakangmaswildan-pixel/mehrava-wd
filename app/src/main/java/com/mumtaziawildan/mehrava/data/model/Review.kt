package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Verified client review linked 1:1 to a COMPLETED booking.
 * Deterministic document ID equals [bookingId] to guarantee at most one review per booking.
 */
@Keep
@IgnoreExtraProperties
data class Review(
    val reviewId: String = "",
    val bookingId: String = "",
    val storeId: String = "",
    val serviceId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
