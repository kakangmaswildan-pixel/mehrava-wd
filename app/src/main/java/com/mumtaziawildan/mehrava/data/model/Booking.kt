package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.roundToLong

@Keep
@IgnoreExtraProperties
data class Booking(
    val bookingId: String = "",
    val bookingCode: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val vendorId: String = "",
    val storeId: String = "",
    val storeName: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val servicePrice: Double = 0.0,
    val dpPercent: Int = 30,
    val dpAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val bankNameSnapshot: String = "",
    val bankAccountNumberSnapshot: String = "",
    val bankAccountHolderSnapshot: String = "",
    val cancellationPolicySnapshot: String = "",
    val eventDate: String = "",
    val eventLocation: String = "",
    val eventPlaceId: String = "",
    val eventLatitude: Double = 0.0,
    val eventLongitude: Double = 0.0,
    val note: String = "",
    val status: String = BookingStatus.PENDING.name,
    val paymentStatus: String = PaymentStatus.UNPAID.name,
    val statusReason: String = "",
    val hasReview: Boolean = false,
    val quotationId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val acceptedAt: Long = 0L,
    val confirmedAt: Long = 0L,
    val inProgressAt: Long = 0L,
    val completedAt: Long = 0L,
    val cancelledAt: Long = 0L
) {
    fun servicePriceRupiah(): Long = servicePrice.roundToLong().coerceAtLeast(0L)
    fun dpAmountRupiah(): Long = dpAmount.roundToLong().coerceAtLeast(0L)
    fun remainingAmountRupiah(): Long = remainingAmount.roundToLong().coerceAtLeast(0L)

    fun eventGeoLocation(): GeoLocation = GeoLocation(
        address = eventLocation,
        placeId = eventPlaceId,
        latitude = eventLatitude,
        longitude = eventLongitude
    )
}
