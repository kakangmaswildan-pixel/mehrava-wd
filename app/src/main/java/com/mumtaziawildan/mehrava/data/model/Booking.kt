package com.mumtaziawildan.mehrava.data.model

import androidx.annotation.Keep

@Keep
data class Booking(
    val bookingId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val vendorId: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val servicePrice: Double = 0.0,
    val eventDate: String = "",
    val eventLocation: String = "",
    val note: String = "",
    val status: String = BookingStatus.PENDING.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
